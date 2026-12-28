package com.example.demo.member4;

import static org.junit.jupiter.api.Assertions.*;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Renders actual Thymeleaf templates through embedded Tomcat, with isolated browser sessions. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BankingPageFlowTests {
    @LocalServerPort int port;
    HttpClient client;
    @BeforeEach void browser() { client = HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build(); }
    URI url(String path) { return URI.create("http://127.0.0.1:"+port+path); }
    HttpResponse<String> get(String path) throws Exception { return client.send(HttpRequest.newBuilder(url(path)).GET().build(),HttpResponse.BodyHandlers.ofString()); }
    HttpResponse<String> post(String path, Map<String,String> fields) throws Exception {
        var page = get("/banking/accounts");
        var token = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(page.body());
        assertTrue(token.find(), "Banking form CSRF token missing");
        var submitted = new java.util.HashMap<>(fields);
        submitted.put("_csrf", token.group(1));
        String body = submitted.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).reduce((a,b) -> a+"&"+b).orElse("");
        return client.send(HttpRequest.newBuilder(url(path)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    String location(HttpResponse<String> response) { assertEquals(302,response.statusCode(),response.body()); return response.headers().firstValue("location").orElseThrow(); }
    String page(String path,String text) throws Exception { var result = get(path); assertEquals(200,result.statusCode(),result.body()); assertTrue(result.body().contains(text),result.body()); return result.body(); }

    @Test void completeAccountAndWithdrawalJourneyRendersEveryView() throws Exception {
        accountAndWithdrawalJourney(false);
    }
    @Test void signedInCustomerJourneyUpdatesSharedWalletAndTransactions() throws Exception {
        location(post("/wallets/login", Map.of("username", "alex.morgan@example.test", "password", "EtiqaCustomer123!")));
        page("/wallets/balance", "2,450.00");
        accountAndWithdrawalJourney(true);
    }
    void accountAndWithdrawalJourney(boolean integrated) throws Exception {
        page("/","Customer Portal"); page("/transactions/customer","Bank accounts");
        assertEquals("/banking/withdrawals/new",location(get("/transactions/customer/withdrawal")));
        page("/banking/accounts","Saved payout accounts");
        page("/banking/accounts/new","Add bank account");
        var fields = Map.of("bank","Public Bank","holder","Alex Morgan","number","123456789012","nickname","Demo");
        String detail = location(post("/banking/accounts/save",fields));
        page(detail,"Public Bank"); page(detail+"/edit","Edit bank account");
        var updated = new java.util.HashMap<>(fields); updated.put("id",detail.substring(detail.lastIndexOf('/')+1)); updated.put("nickname","Updated savings");
        assertEquals(detail,location(post("/banking/accounts/save",updated)));
        page(detail,"Updated savings");
        page(detail+"/remove","Remove this bank account?");
        assertEquals("/banking/accounts",location(post(detail+"/remove",Map.of())));
        assertEquals(404,get(detail).statusCode());
        page("/banking/withdrawals/new","Withdrawal details");
        var invalid = post("/banking/withdrawals/review",Map.of("accountId","bank-1","amount","3000"));
        assertEquals(200,invalid.statusCode()); assertTrue(invalid.body().contains(integrated ? "Insufficient available sample wallet balance" : "exceeds your available sample balance"), invalid.body());
        assertEquals("/banking/withdrawals/review",location(post("/banking/withdrawals/review",Map.of("accountId","bank-1","amount","250"))));
        String review = page("/banking/withdrawals/review","Check your withdrawal");
        var match = Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(review); assertTrue(match.find(),review);
        String token = match.group(1);
        String success = location(post("/banking/withdrawals/submit",Map.of("token",token)));
        page(success,"Demo request submitted");
        String request = success.replace("/success","");
        page("/banking/withdrawals","2,200.00"); page(request,"funds reserved");
        page("/banking/withdrawals?status=Pending&accountId=bank-1", "WD-1002");
        page("/banking/withdrawals?status=Pending&accountId=bank-2", "No requests in this view");
        if (integrated) {
            page("/wallets/balance", "2,200.00");
            page("/transactions/customer", "2,200.00");
            page("/transactions/customer/history", "WITHDRAWAL-WD-1002");
        }
        page("/banking/accounts/bank-1/remove","Account is in use");
        assertEquals("/banking/accounts/bank-1/remove",location(post("/banking/accounts/bank-1/remove",Map.of())));
        page(request+"/cancel","Cancel this request?");
        assertEquals(request,location(post(request+"/cancel",Map.of())));
        page(request,"funds released"); page("/banking/withdrawals?status=Cancelled","WD-1002");
        page("/banking/withdrawals","2,450.00");
        if (integrated) {
            page("/wallets/balance", "2,450.00");
            page("/transactions/customer", "2,450.00");
        }
        assertEquals("/banking/withdrawals/new",location(post("/banking/withdrawals/submit",Map.of("token",token))));
        page("/banking/withdrawals?status=Pending","No requests in this view");
    }
    @Test void accountBindingAndFieldErrorsRedisplayTheFormWithoutSaving() throws Exception {
        var response = post("/banking/accounts/save", Map.of("bank", "", "holder", "", "number", "abc", "nickname", "x".repeat(36), "defaultAccount", "invalid"));
        assertEquals(200, response.statusCode());
        for (String message : java.util.List.of("Select a bank from the list.", "Enter an account holder name", "Enter an account number", "Keep the nickname", "Choose a valid default account option."))
            assertTrue(response.body().contains(message), response.body());
        var duplicate = post("/banking/accounts/save", Map.of("bank", "Maybank", "holder", "Alex Morgan", "number", "112233444821", "nickname", "Duplicate"));
        assertEquals(200, duplicate.statusCode());
        assertTrue(duplicate.body().contains("This bank account is already saved."));
        assertFalse(page("/banking/accounts", "Maybank").contains("Duplicate"));
    }

    @Test void sessionsAreIsolatedAndEmptyStatesStayNavigable() throws Exception {
        page("/banking/accounts","Maybank");
        post("/banking/accounts/bank-1/remove",Map.of()); post("/banking/accounts/bank-2/remove",Map.of());
        page("/banking/accounts","No saved accounts yet");
        page("/banking/withdrawals/new","Save a bank account before");
        assertEquals(404,get("/banking/accounts/not-found").statusCode());
        assertEquals(404,get("/banking/withdrawals/not-found").statusCode());
        browser(); page("/banking/accounts","Maybank");
    }


    @Test void customerMenuOrderStaysConsistentAcrossIntegratedModules() throws Exception {
        String[] labels = {"Dashboard", "My Wallet Balance", "Bank accounts", "Withdrawal history", "Transactions", "Payouts", "Request Withdrawal"};
        for (String path : new String[]{"/transactions/customer", "/transactions/customer/history", "/payouts/customer", "/banking/accounts", "/banking/withdrawals/new", "/banking/withdrawals"}) {
            String html = page(path, "Customer navigation");
            var nav = Pattern.compile("<nav aria-label=\"Customer navigation\">(.*?)</nav>", Pattern.DOTALL).matcher(html);
            assertTrue(nav.find(), path);
            int previous = -1;
            for (String label : labels) {
                int index = nav.group(1).indexOf(">" + label + "</a>");
                assertTrue(index > previous, "Wrong menu order on " + path + ": " + label);
                previous = index;
            }
            assertEquals(1, Pattern.compile("aria-current=\"page\"").matcher(nav.group(1)).results().count(), path);
        }
    }

    @Test void sidebarFragmentsStayPortalSpecificAndHighlightCurrentPage() throws Exception {
        Map<String,String> customerPages = Map.of(
            "/transactions/customer", "/transactions/customer",
            "/transactions/customer/history", "/transactions/customer/history",
            "/payouts/customer", "/payouts/customer",
            "/banking/accounts", "/banking/accounts",
            "/banking/withdrawals/new", "/transactions/customer/withdrawal",
            "/banking/withdrawals", "/banking/withdrawals"
        );
        for (var entry : customerPages.entrySet()) {
            assertSidebar(entry.getKey(), "Customer navigation", "Administrator navigation", entry.getValue());
        }

        Map<String,String> adminPages = Map.of(
            "/transactions/admin", "/transactions/admin",
            "/transactions/admin/manage", "/transactions/admin/manage",
            "/transactions/admin/record", "/transactions/admin/record",
            "/transactions/admin/audit", "/transactions/admin/audit",
            "/payouts/admin", "/payouts/admin",
            "/payouts/admin/record", "/payouts/admin"
        );
        for (var entry : adminPages.entrySet()) {
            assertSidebar(entry.getKey(), "Administrator navigation", "Customer navigation", entry.getValue());
        }
    }

    @Test void receiptPreviewIsSharedAndOnlyCompletedCustomerRowsHaveReceiptActions() throws Exception {
        String customerPage = page("/transactions/customer/history", "receiptPreviewDialog");
        var rows = Pattern.compile("<tr data-id=\"([^\"]+)\"[^>]*>(.*?)</tr>", Pattern.DOTALL).matcher(customerPage);
        int completedRows = 0;
        while (rows.find()) {
            String row = rows.group(2);
            var status = Pattern.compile("data-status=\"([^\"]+)\"").matcher(rows.group(0));
            assertTrue(status.find(), rows.group(0));
            boolean hasReceiptAction = row.contains("data-preview-receipt");
            assertEquals("completed".equals(status.group(1)), hasReceiptAction, rows.group(1));
            if (hasReceiptAction) {
                completedRows++;
            }
        }
        assertEquals(3, completedRows);
        assertTrue(customerPage.contains("id=\"receiptTransactionType\""));
        assertTrue(customerPage.contains("Download PDF"));
        assertTrue(customerPage.contains("/js/transaction-receipts.js"));

        String adminPage = page("/transactions/admin/manage", "receiptPreviewDialog");
        assertTrue(adminPage.contains("/js/transaction-receipts.js"));
        assertTrue(adminPage.contains("/js/admin-transactions.js"));
    }

    @Test void landingPageRoutesToSeparateDemoLoginPages() throws Exception {
        String landingPage = page("/", "Your Money.");
        assertTrue(landingPage.contains("href=\"/login/customer\""));
        assertTrue(landingPage.contains("href=\"/login/admin\""));
        assertFalse(landingPage.contains("href=\"/transactions/customer\""));
        assertFalse(landingPage.contains("href=\"/transactions/admin\""));

        String customerPage = page("/login/customer", "Welcome Back");
        assertTrue(customerPage.contains("type=\"email\""));
        assertTrue(customerPage.contains("data-toggle-password"));
        assertTrue(customerPage.contains("Remember me"));
        assertTrue(customerPage.contains("Register here"));
        assertTrue(customerPage.contains("href=\"/login/admin\""));
        assertTrue(customerPage.contains("action=\"/wallets/login\""));
        assertTrue(customerPage.contains("/js/login.js"));
        assertTrue(customerPage.contains("name=\"password\""));

        String adminPage = page("/login/admin", "Administrator Portal");
        assertTrue(adminPage.contains("Sign in to access the administration dashboard."));
        assertTrue(adminPage.contains("Admin ID or email"));
        assertTrue(adminPage.contains("Admin Sign In"));
        assertTrue(adminPage.contains("authorized administrators"));
        assertTrue(adminPage.contains("href=\"/login/customer\""));
        assertTrue(adminPage.contains("action=\"/wallets/login\""));
        assertTrue(adminPage.contains("/js/login.js"));
        assertTrue(adminPage.contains("name=\"password\""));

        page("/transactions/customer", "Bank accounts");
        page("/transactions/admin", "Admin Dashboard");
    }

    private void assertSidebar(String path, String expectedPortal, String unexpectedPortal, String activeHref) throws Exception {
        String body = page(path, expectedPortal);
        assertFalse(body.contains(unexpectedPortal), body);
        var activeLink = Pattern.compile("<a(?=[^>]*class=\"nav-link active\")(?=[^>]*href=\"" + Pattern.quote(activeHref) + "(?:;[^\"]*)?\")[^>]*>");
        assertTrue(activeLink.matcher(body).find(), body);
        if (expectedPortal.equals("Customer navigation")) {
            int sidebarStart = body.indexOf("<aside");
            int sidebarEnd = body.indexOf("</aside>", sidebarStart) + "</aside>".length();
            var withdrawalLinks = Pattern.compile("<a[^>]*>Request withdrawal</a>", Pattern.CASE_INSENSITIVE).matcher(body.substring(sidebarStart, sidebarEnd));
            assertTrue(withdrawalLinks.find(), body);
            assertFalse(withdrawalLinks.find(), body);
        }
    }
}
