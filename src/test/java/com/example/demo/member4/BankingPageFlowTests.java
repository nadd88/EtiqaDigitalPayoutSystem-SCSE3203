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
    @org.springframework.beans.factory.annotation.Autowired com.example.demo.member1.WalletDemoState wallets;
    void newClient() { client = HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build(); }
    void login(String username, String password) throws Exception { location(post("/wallets/login", Map.of("username", username, "password", password))); }
    void customerLogin() throws Exception { login("alex.morgan@example.test", "EtiqaCustomer123!"); }
    void staffLogin() throws Exception { login("staff", "EtiqaStaff123!"); }
    @BeforeEach void browser() throws Exception {
        newClient(); customerLogin(); location(post("/banking/demo/reset", Map.of()));
        wallets.restoreBankingSample(new java.math.BigDecimal("2450.00"), new java.math.BigDecimal("0.00"));
    }
    URI url(String path) { return URI.create("http://127.0.0.1:"+port+"/").resolve(path); }
    HttpResponse<String> get(String path) throws Exception { return client.send(HttpRequest.newBuilder(url(path)).GET().build(),HttpResponse.BodyHandlers.ofString()); }
    HttpResponse<String> getHtml(String path) throws Exception { return client.send(HttpRequest.newBuilder(url(path)).header("Accept","text/html").GET().build(),HttpResponse.BodyHandlers.ofString()); }
    HttpResponse<String> csrfPage() throws Exception {
        var page = get("/login/customer");
        if (page.statusCode() == 302) page=get(location(page));
        return page;
    }
    HttpResponse<String> post(String path, Map<String,String> fields) throws Exception {
        var page = csrfPage();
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
        accountAndWithdrawalJourney(true);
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
        String requestId = request.substring(request.lastIndexOf('/')+1);
        page("/banking/withdrawals","2,200.00"); page(request,"funds reserved");
        page("/banking/withdrawals?status=Pending&accountId=bank-1", requestId);
        page("/banking/withdrawals?status=Pending&accountId=bank-2", "No requests in this view");
        if (integrated) {
            page("/wallets/balance", "2,200.00");
            page("/transactions/customer", "2,200.00");
            page("/transactions/customer/history", "WITHDRAWAL-" + requestId);
        }
        page("/banking/accounts/bank-1/remove","Account is in use");
        assertEquals("/banking/accounts/bank-1/remove",location(post("/banking/accounts/bank-1/remove",Map.of())));
        page(request+"/cancel","Cancel this request?");
        assertEquals(request,location(post(request+"/cancel",Map.of())));
        page(request,"funds released"); page("/banking/withdrawals?status=Cancelled",requestId);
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

    @Test void sameCustomerSeesSharedSavedDataAcrossSessionsAndEmptyStatesStayNavigable() throws Exception {
        page("/banking/accounts","Maybank");
        post("/banking/accounts/bank-1/remove",Map.of()); post("/banking/accounts/bank-2/remove",Map.of());
        page("/banking/accounts","No saved accounts yet");
        page("/banking/withdrawals/new","Save a bank account before");
        assertEquals(404,get("/banking/accounts/not-found").statusCode());
        assertEquals(404,get("/banking/withdrawals/not-found").statusCode());
        newClient(); customerLogin(); page("/banking/accounts","No saved accounts yet");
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
        staffLogin();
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
        assertTrue(customerPage.contains("/vendor/jspdf-4.2.1.umd.min.js"));
        assertFalse(customerPage.contains("cdnjs.cloudflare.com"));
        assertEquals(200, get("/vendor/jspdf-4.2.1.umd.min.js").statusCode());

        staffLogin();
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

        newClient();
        String customerPage = page("/login/customer", "Welcome Back");
        assertTrue(customerPage.contains("type=\"email\""));
        assertTrue(customerPage.contains("data-toggle-password"));
        assertFalse(customerPage.contains("Remember me"));
        assertFalse(customerPage.contains("Register here"));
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

        customerLogin(); page("/transactions/customer", "Bank accounts");
        staffLogin(); page("/transactions/admin", "Admin Dashboard");
    }


    String reviewToken(String amount) throws Exception {
        location(post("/banking/withdrawals/review", Map.of("accountId", "bank-1", "amount", amount)));
        var matcher=Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(page("/banking/withdrawals/review", "Check your withdrawal"));
        assertTrue(matcher.find()); return matcher.group(1);
    }
    String submitRequest(String amount) throws Exception {
        return location(post("/banking/withdrawals/submit", Map.of("token", reviewToken(amount)))).replace("/success", "");
    }
    @Test void protectedPortalsAndCsrfAreEnforced() throws Exception {
        newClient();
        assertEquals(302, get("/banking/accounts").statusCode());
        assertEquals(302, get("/transactions/admin").statusCode());
        customerLogin();
        assertEquals(403, get("/banking-admin/withdrawals").statusCode());
        assertEquals(403, get("/payouts/admin").statusCode());
        assertEquals(403, post("/banking-admin/withdrawals/WD-1001/complete", Map.of()).statusCode());
        var noCsrf=client.send(HttpRequest.newBuilder(url("/banking/demo/reset")).POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(403, noCsrf.statusCode());
        staffLogin();
        assertEquals(403, get("/banking/accounts").statusCode());
        assertEquals(403, get("/transactions/customer").statusCode());
    }
    @Test void separateSessionsKeepTheirOwnWithdrawalReview() throws Exception {
        String first=reviewToken("250");
        var firstClient=client;
        newClient(); customerLogin();
        String second=reviewToken("100");
        var secondClient=client;
        client=firstClient;
        String one=location(post("/banking/withdrawals/submit", Map.of("token", first)));
        page(one,"250.00");
        client=secondClient;
        String two=location(post("/banking/withdrawals/submit", Map.of("token", second)));
        page(two,"100.00");
        page("/banking/withdrawals", "2,100.00");
        assertNotEquals(one,two);
    }
    HttpRequest submitFormRequest(String token) throws Exception {
        var matcher=Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(csrfPage().body());
        assertTrue(matcher.find());
        String body="token="+URLEncoder.encode(token,StandardCharsets.UTF_8)+"&_csrf="+URLEncoder.encode(matcher.group(1),StandardCharsets.UTF_8);
        return HttpRequest.newBuilder(url("/banking/withdrawals/submit")).header("Content-Type","application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
    }
    @Test void concurrentSessionSubmissionsCannotOverReserveTheWallet() throws Exception {
        var first=reviewToken("2000"); var firstClient=client; var firstRequest=submitFormRequest(first);
        newClient(); customerLogin();
        var second=reviewToken("2000"); var secondClient=client; var secondRequest=submitFormRequest(second);
        var a=firstClient.sendAsync(firstRequest,HttpResponse.BodyHandlers.ofString());
        var b=secondClient.sendAsync(secondRequest,HttpResponse.BodyHandlers.ofString());
        var one=a.get(10,java.util.concurrent.TimeUnit.SECONDS);
        var two=b.get(10,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(302,one.statusCode()); assertEquals(302,two.statusCode());
        var outcomes=java.util.List.of(location(one),location(two));
        assertEquals(1,outcomes.stream().filter(x -> x.endsWith("/success")).count());
        assertEquals(1,outcomes.stream().filter(x -> x.equals("/banking/withdrawals/new")).count());
        assertEquals(new java.math.BigDecimal("450.00"),wallets.primaryWallet().availableFunds());
        assertEquals(new java.math.BigDecimal("2000.00"),wallets.primaryWallet().reservedFunds());
    }

    @Test void staffCompletionAndRejectionUpdateWalletOnceAndRetainHistory() throws Exception {
        String completed=submitRequest("250");
        String id=completed.substring(completed.lastIndexOf('/')+1);
        staffLogin(); page("/banking-admin/withdrawals", "Complete simulation");
        location(post("/banking-admin/withdrawals/"+id+"/complete", Map.of()));
        location(post("/banking-admin/withdrawals/"+id+"/complete", Map.of()));
        location(post("/banking-admin/withdrawals/"+id+"/reject", Map.of()));
        customerLogin(); page(completed,"Completed");
        page("/wallets/balance", "2,200.00");
        assertEquals(new java.math.BigDecimal("0.00"), wallets.primaryWallet().reservedFunds());
        location(post(completed+"/cancel", Map.of()));
        assertEquals(new java.math.BigDecimal("2200.00"), wallets.primaryWallet().balance());
        String rejected=submitRequest("100");
        String rejectId=rejected.substring(rejected.lastIndexOf('/')+1);
        staffLogin(); location(post("/banking-admin/withdrawals/"+rejectId+"/reject", Map.of("reason", "Account details require review")));
        customerLogin(); page(rejected,"Account details require review");
        assertEquals(new java.math.BigDecimal("2200.00"), wallets.primaryWallet().availableFunds());
        assertEquals(new java.math.BigDecimal("0.00"), wallets.primaryWallet().reservedFunds());
        page("/transactions/customer/history", "WITHDRAWAL-"+id);
    }

    @Test void signInContinuesSafeRequestedPageAndKeepsPortalsSeparate() throws Exception {
        newClient();
        assertTrue(location(get("/banking/withdrawals?status=Pending")).contains("/login/customer"));
        String resumed=location(post("/wallets/login", Map.of("username","alex.morgan@example.test","password","EtiqaCustomer123!")));
        assertTrue(resumed.startsWith("/banking/withdrawals?status=Pending"), resumed);
        assertFalse(resumed.startsWith("http"));
        assertEquals("/transactions/customer",location(get("/login/customer")));
        page("/login/admin", "Administrator Portal");
        newClient();
        assertTrue(location(get("/banking-admin/withdrawals")).contains("/login/admin"));
        String staff=location(post("/wallets/login", Map.of("username","staff","password","EtiqaStaff123!")));
        assertEquals("/banking-admin/withdrawals",staff);
        assertEquals("/transactions/admin",location(get("/login/admin")));
    }
    @Test void signOutAndRoleSwitchInvalidateOldDraftsAndHaveRecoveryPages() throws Exception {
        String draft=reviewToken("10");
        staffLogin(); customerLogin();
        assertEquals("/banking/withdrawals/new", location(get("/banking/withdrawals/review")));
        assertEquals("/banking/withdrawals/new", location(post("/banking/withdrawals/submit",Map.of("token",draft))));
        var forbidden=getHtml("/transactions/admin");
        assertEquals(403,forbidden.statusCode());
        assertTrue(forbidden.body().contains("Return to my portal"));
        var missing=getHtml("/banking/accounts/missing-record");
        assertEquals(404,missing.statusCode());
        assertTrue(missing.body().contains("This page or record is no longer available"));
        assertFalse(missing.body().contains("org.springframework"));
        location(post("/wallets/logout",Map.of()));
        assertEquals(302,get("/banking/accounts").statusCode());
    }
    @Test void browserSecurityHeadersAndNonExecutableAdminDataArePresent() throws Exception {
        var response=get("/banking/accounts");
        assertEquals("nosniff",response.headers().firstValue("X-Content-Type-Options").orElseThrow());
        assertEquals("DENY",response.headers().firstValue("X-Frame-Options").orElseThrow());
        assertTrue(response.headers().firstValue("Cache-Control").orElseThrow().contains("no-store"));
        String csp=response.headers().firstValue("Content-Security-Policy").orElseThrow();
        assertTrue(csp.contains("script-src 'self'") && csp.contains("form-action 'self'") && csp.contains("frame-ancestors 'none'"));
        assertFalse(csp.contains("'unsafe-eval'"));
        staffLogin();
        String admin=page("/transactions/admin/manage", "integratedTransactionData");
        assertTrue(admin.contains("type=\"application/json\""));
        assertFalse(admin.contains("window.etiqaIntegratedTransactions ="));
        assertTrue(admin.contains("/js/admin-bootstrap.js"));
    }

    @Test void selectedAccountAndNewAccountContinueIntoTheWithdrawalJourney() throws Exception {
        String details=page("/banking/accounts/bank-2","CIMB Bank");
        assertTrue(details.contains("/banking/withdrawals/new?accountId=bank-2"));
        String selected=page("/banking/withdrawals/new?accountId=bank-2","Withdrawal details");
        assertTrue(Pattern.compile("<option(?=[^>]*value=\"bank-2\")(?=[^>]*selected)[^>]*>").matcher(selected).find(),selected);
        page("/banking/accounts/new?continueTo=withdrawal","Save and continue");
        String destination=location(post("/banking/accounts/save",Map.of("bank","Public Bank","holder","Alex Morgan","number","123456789012","nickname","Continue test","continueTo","withdrawal")));
        assertTrue(destination.startsWith("/banking/withdrawals/new?accountId="));
        String form=page(destination,"Withdrawal details");
        String id=destination.substring(destination.indexOf("accountId=")+10);
        assertTrue(Pattern.compile("<option(?=[^>]*value=\""+Pattern.quote(id)+"\")(?=[^>]*selected)[^>]*>").matcher(form).find(),form);
        assertTrue(form.contains("Public Bank"));
    }
    @Test void anotherCustomersWalletCannotBeReadOrModified() throws Exception {
        assertEquals(404,get("/wallets/EMW-3192").statusCode());
        assertEquals(403,get("/wallets/EMW-3192/edit").statusCode());
        assertEquals(403,post("/wallets/EMW-3192/deactivate",Map.of()).statusCode());
        assertEquals(403,post("/wallets/save",Map.of("id","EMW-3192","customerName","Changed","email","someone@example.test","currency","MYR")).statusCode());
        assertEquals("Jamie Lee",wallets.wallet("EMW-3192").customerName());
    }
    @Test void processingNotesRenderAsTextAndCannotCreateScripts() throws Exception {
        String request=submitRequest("10"); String id=request.substring(request.lastIndexOf('/')+1);
        staffLogin(); String note="<script>window.untrustedNote=1</script>";
        location(post("/banking-admin/withdrawals/"+id+"/reject",Map.of("reason",note)));
        String admin=page("/transactions/admin/manage","integratedTransactionData");
        assertFalse(admin.contains(note));
        customerLogin(); String detail=page(request,"Processing note");
        assertTrue(detail.contains("&lt;script&gt;"));
        assertFalse(detail.contains(note));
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
