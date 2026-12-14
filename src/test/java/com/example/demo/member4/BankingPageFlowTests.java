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
        String body = fields.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(),StandardCharsets.UTF_8)+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).reduce((a,b) -> a+"&"+b).orElse("");
        return client.send(HttpRequest.newBuilder(url(path)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
    }
    String location(HttpResponse<String> response) { assertEquals(302,response.statusCode(),response.body()); return response.headers().firstValue("location").orElseThrow(); }
    String page(String path,String text) throws Exception { var result = get(path); assertEquals(200,result.statusCode(),result.body()); assertTrue(result.body().contains(text),result.body()); return result.body(); }

    @Test void completeAccountAndWithdrawalJourneyRendersEveryView() throws Exception {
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
        assertEquals(200,invalid.statusCode()); assertTrue(invalid.body().contains("exceeds your available sample balance"));
        assertEquals("/banking/withdrawals/review",location(post("/banking/withdrawals/review",Map.of("accountId","bank-1","amount","250"))));
        String review = page("/banking/withdrawals/review","Check your withdrawal");
        var match = Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(review); assertTrue(match.find(),review);
        String token = match.group(1);
        String success = location(post("/banking/withdrawals/submit",Map.of("token",token)));
        page(success,"Demo request submitted");
        String request = success.replace("/success","");
        page("/banking/withdrawals","2,200.00"); page(request,"funds reserved");
        page("/banking/accounts/bank-1/remove","Account is in use");
        assertEquals("/banking/accounts/bank-1/remove",location(post("/banking/accounts/bank-1/remove",Map.of())));
        page(request+"/cancel","Cancel this request?");
        assertEquals(request,location(post(request+"/cancel",Map.of())));
        page(request,"funds released"); page("/banking/withdrawals?status=Cancelled","WD-1002");
        page("/banking/withdrawals","2,450.00");
        assertEquals("/banking/withdrawals/new",location(post("/banking/withdrawals/submit",Map.of("token",token))));
        page("/banking/withdrawals?status=Pending","No requests in this view");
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
    @Test void customerSidebarKeepsLabelsOrderAndOneCurrentPageAcrossModules() throws Exception {
        var paths = new String[]{"/transactions/customer", "/transactions/customer/history", "/banking/accounts", "/banking/withdrawals/new", "/banking/withdrawals"};
        var labels = java.util.List.of("Dashboard", "Transactions", "Bank accounts", "Request withdrawal", "Withdrawal history");
        for (int i = 0; i < paths.length; i++) {
            String html = page(paths[i], "customer-sidebar.css");
            var sidebar = Pattern.compile("<aside\\b.*?</aside>", Pattern.DOTALL).matcher(html);
            assertTrue(sidebar.find(), html);
            String aside = sidebar.group();
            var nav = Pattern.compile("<nav\\b.*?</nav>", Pattern.DOTALL).matcher(aside);
            assertTrue(nav.find());
            String links = nav.group();
            int previous = -1;
            for (String label : labels) {
                int index = links.indexOf(">" + label + "</a>");
                assertTrue(index > previous, "Wrong sidebar order on " + paths[i]);
                previous = index;
            }
            assertEquals(1, Pattern.compile("aria-current=\"page\"").matcher(links).results().count());
            var current = Pattern.compile("<a[^>]*aria-current=\"page\"[^>]*>([^<]+)</a>").matcher(links);
            assertTrue(current.find());
            assertEquals(labels.get(i), current.group(1));
        }
    }

}
