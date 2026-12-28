package com.example.demo;

import com.example.demo.member1.WalletDemoState;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoIntegrationTests {
    @Test void completedPayoutCreditsOnceAndCreatesOneRecord() {
        var wallets = new WalletDemoState();
        var demo = new DemoIntegration(wallets);
        var first = demo.credit("test-reference", "PAY1006", "CUS1001", new BigDecimal("350.00"));
        assertEquals(new BigDecimal("2800.00"), wallets.primaryWallet().balance());
        assertEquals(first, demo.credit("test-reference", "PAY1006", "CUS1001", new BigDecimal("350.00")));
        assertEquals(new BigDecimal("2800.00"), wallets.primaryWallet().balance());
        assertEquals(1, demo.transactions(false).size());
        assertEquals("completed", demo.transactions(false).getFirst().status());
        assertThrows(IllegalArgumentException.class, () -> demo.credit("test-reference","PAY1006","CUS1001",new BigDecimal("400.00")));
    }
    @Test void unknownCustomerAndInactiveWalletCannotBeCredited() {
        var wallets = new WalletDemoState();
        var demo = new DemoIntegration(wallets);
        assertThrows(IllegalArgumentException.class, () -> demo.credit("a","PAY1006","CUS9999",new BigDecimal("10.00")));
        wallets.deactivate("EMW-2048");
        assertThrows(IllegalArgumentException.class, () -> demo.credit("b","PAY1006","CUS1001",new BigDecimal("10.00")));
        assertEquals(new BigDecimal("2450.00"), wallets.primaryWallet().balance());
    }
    @Test void withdrawalReservesAndCancellationReleasesSameWallet() {
        var wallets = new WalletDemoState();
        var demo = new DemoIntegration(wallets);
        var banking = demo.banking();
        var review = banking.prepareReview("bank-1","250.00");
        var request = banking.submit(review.token());
        assertEquals(new BigDecimal("2450.00"), wallets.primaryWallet().balance());
        assertEquals(new BigDecimal("2200.00"), wallets.primaryWallet().availableFunds());
        assertEquals(new BigDecimal("250.00"), wallets.primaryWallet().reservedFunds());
        assertEquals("pending", demo.transactions(false).getFirst().status());
        assertThrows(IllegalArgumentException.class, () -> banking.submit(review.token()));
        assertTrue(banking.cancel(request.id()));
        assertFalse(banking.cancel(request.id()));
        assertEquals(new BigDecimal("2450.00"), wallets.primaryWallet().availableFunds());
        assertEquals(new BigDecimal("0.00"), wallets.primaryWallet().reservedFunds());
        assertEquals("cancelled", demo.transactions(false).getFirst().status());
    }
    @Test void customerOnlySeesLinkedDemoTransactions() {
        var demo = new DemoIntegration(new WalletDemoState());
        demo.credit("alex","PAY1006","CUS1001",new BigDecimal("100.00"));
        demo.credit("jamie","PAY1007","CUS1002",new BigDecimal("80.00"));
        assertEquals(2,demo.transactions(true).size());
        assertEquals(1,demo.transactions(false).size());
        assertEquals("CUS1001",demo.transactions(false).getFirst().customerId());
    }
}
