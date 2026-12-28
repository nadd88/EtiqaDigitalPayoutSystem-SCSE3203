package com.example.demo.member4;

import com.example.demo.DemoApplication;
import com.example.demo.DemoIntegration;
import com.example.demo.member1.WalletDemoState;
import com.example.demo.member4.persistence.BankingPersistenceService;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import static org.junit.jupiter.api.Assertions.*;

class BankingRestartTests {
    @TempDir Path directory;
    ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(DemoApplication.class).run(
            "--server.port=0", "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("banking"),
            "--spring.jpa.hibernate.ddl-auto=update", "--etiqa.banking.persistence-enabled=true");
    }
    void assertSignedInPages(ConfigurableApplicationContext app) {
        try {
            int port = Integer.parseInt(app.getEnvironment().getProperty("local.server.port"));
            var client = java.net.http.HttpClient.newBuilder()
                .cookieHandler(new java.net.CookieManager(null, java.net.CookiePolicy.ACCEPT_ALL)).build();
            var base = "http://127.0.0.1:" + port;
            var login = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/login/customer")).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
            var csrf = java.util.regex.Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(login.body());
            assertTrue(csrf.find());
            var response = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + "/wallets/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("username=alex.morgan%40example.test&password=EtiqaCustomer123!&_csrf=" + csrf.group(1))).build(), java.net.http.HttpResponse.BodyHandlers.ofString());
            assertEquals(302, response.statusCode());
            for (var route : java.util.List.of("/banking/accounts", "/banking/withdrawals/new", "/banking/withdrawals")) {
                var page = client.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(base + route)).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                assertEquals(200, page.statusCode());
                assertTrue(page.body().contains("Saved locally in the classroom database"));
            }
        } catch (Exception failure) { throw new AssertionError(failure); }
    }
    @Test void accountsPendingRequestsAndReservationsSurviveApplicationRestart() {
        String accountId;
        String requestId;
        try (var app = start()) {
            var demo = app.getBean(DemoIntegration.class);
            var banking = demo.banking();
            assertTrue(banking.isPersistent());
            assertSignedInPages(app);
            demo.credit("restart-credit", "PAY9001", "CUS1001", new BigDecimal("350.00"));
            var form = new BankAccountForm();
            form.setBank("Public Bank"); form.setHolder("Alex Morgan");
            form.setNumber("123456789012"); form.setNickname("Before restart");
            accountId = banking.saveAccount(null, form).id();
            form.setNickname("Saved nickname");
            banking.saveAccount(accountId, form);
            var review = banking.prepareReview(accountId, "250.00");
            requestId = banking.submit(review.token()).id();
            assertFalse(banking.removeAccount(accountId));
            assertEquals(new BigDecimal("2550.00"), banking.getAvailable());
        }
        try (var app = start()) {
            var banking = app.getBean(DemoIntegration.class).banking();
            var integration = app.getBean(DemoIntegration.class);
            assertEquals("PAYOUT-PAY9001", integration.credit("restart-credit", "PAY9001", "CUS1001", new BigDecimal("350.00")).id());
            assertTrue(integration.transactions(false).stream().anyMatch(e -> e.id().equals("PAYOUT-PAY9001")));
            assertThrows(IllegalArgumentException.class, () -> integration.credit("new-reference", "PAY9001", "CUS1001", new BigDecimal("350.00")));
            assertThrows(IllegalArgumentException.class, () -> integration.credit("restart-credit", "PAY9002", "CUS1001", new BigDecimal("350.00")));
            assertEquals("Saved nickname", banking.account(accountId).nickname());
            assertTrue(banking.request(requestId).isPending());
            assertNull(banking.getReview(), "Unsubmitted review tokens must not survive restart");
            assertEquals(new BigDecimal("2800.00"), app.getBean(WalletDemoState.class).primaryWallet().balance());
            assertEquals(new BigDecimal("2550.00"), banking.getAvailable());
            assertEquals(new BigDecimal("250.00"), banking.getReserved());
            assertTrue(banking.cancel(requestId));
            assertTrue(banking.removeAccount(accountId));
            var restored = new BankingDemoState(new WalletDemoState(), app.getBean(BankingPersistenceService.class));
            assertNull(restored.account(accountId));
            assertEquals("Cancelled", restored.request(requestId).status());
            assertEquals(new BigDecimal("2800.00"), restored.getAvailable());
            var next = restored.submit(restored.prepareReview("bank-1", "10.00").token());
            assertNotEquals(requestId, next.id());
            restored.cancel(next.id());
            for (var account : restored.getAccounts()) assertTrue(restored.removeAccount(account.id()));
            var empty = new BankingDemoState(new WalletDemoState(), app.getBean(BankingPersistenceService.class));
            assertTrue(empty.getAccounts().isEmpty(), "Deleted accounts must not be seeded again");
        }
    }
}
