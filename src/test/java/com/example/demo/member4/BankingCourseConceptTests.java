package com.example.demo.member4;

import com.example.demo.member1.WalletDemoState;
import com.example.demo.member4.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:banking_course;DB_CLOSE_DELAY=-1")
class BankingCourseConceptTests {
    @Autowired BankingPersistenceService persistence;
    @Autowired WithdrawalRepository requests;
    @Autowired BankAccountRepository accounts;
    @Autowired JdbcBankingAudit jdbc;
    @MockitoSpyBean BankingMetadataRepository metadata;
    @MockitoSpyBean PayoutCreditRepository credits;
    @Autowired PayoutCreditStore creditStore;
    @BeforeEach void seed() { credits.deleteAll(); persistence.save(new BankingDemoState().snapshot()); }

    @Test void jpqlAndDerivedQueriesFilterRelatedRecordsAndKeepHistoryAfterRemoval() throws Exception {
        var initial = persistence.load();
        var rows = new ArrayList<>(initial.requests());
        var date = LocalDateTime.of(2026,12,20,10,0);
        rows.add(new WithdrawalRequest("WD-1002", "bank-1", "Maybank", "Alex Morgan", "•••• 4821", new BigDecimal("250.00"), "Pending", date));
        rows.add(new WithdrawalRequest("WD-1003", "bank-2", "CIMB Bank", "Alex Morgan", "•••• 0934", new BigDecimal("100.00"), "Pending", date));
        persistence.save(new BankingDemoState.Snapshot(initial.accounts(), rows, 1004, new BigDecimal("2450.00"), new BigDecimal("350.00")));
        assertTrue(requests.existsByLinkedAccount_IdAndStatus("bank-1", "Pending"));
        assertEquals(List.of("WD-1003", "WD-1002"), persistence.history("Pending", "").stream().map(WithdrawalRequest::id).toList());
        assertEquals(List.of("WD-1002"), persistence.history("Pending", "bank-1").stream().map(WithdrawalRequest::id).toList());
        assertTrue(persistence.history("Pending", "' OR '1'='1").isEmpty());
        assertEquals(2, jdbc.findByStatus("Pending").size());
        assertTrue(jdbc.findByStatus("Pending' OR '1'='1").isEmpty());
        var state = new BankingDemoState(new WalletDemoState(), persistence);
        assertFalse(state.removeAccount("bank-1"));
        assertTrue(state.cancel("WD-1002"));
        assertTrue(state.removeAccount("bank-1"));
        assertFalse(accounts.existsById("bank-1"));
        assertEquals("Cancelled", requests.findById("WD-1002").orElseThrow().getStatus());
        assertNull(requests.findById("WD-1002").orElseThrow().getLinkedAccount());
        assertEquals("Maybank", persistence.history("Cancelled", "bank-1").getFirst().bank());
        assertEquals(3, requests.count(), "Removing the destination must retain historical records");
    }

    @Test void failureAfterRequestWriteRollsBackRowsBalanceAndInMemoryReservation() {
        var wallets = new WalletDemoState();
        var state = new BankingDemoState(wallets, persistence);
        var review = state.prepareReview("bank-1", "250.00");
        doThrow(new IllegalStateException("Simulated metadata write failure")).when(metadata).save(any(BankingMetadataEntity.class));
        assertThrows(IllegalStateException.class, () -> state.submit(review.token()));
        assertFalse(requests.existsById("WD-1002"), "Request INSERT was flushed before failure and must roll back");
        assertEquals(1, requests.count());
        assertEquals(new BigDecimal("0.00"), persistence.load().reserved());
        assertEquals(new BigDecimal("2450.00"), state.getAvailable());
        assertEquals(new BigDecimal("0.00"), wallets.primaryWallet().reservedFunds());
        assertNull(state.request("WD-1002"));
        assertNull(state.getReview());
    }

    @Test void payoutRecordFailureRollsBackBalanceAndDoesNotCreateTransaction() {
        var wallets = new WalletDemoState();
        var integration = new com.example.demo.DemoIntegration(wallets, persistence, creditStore, true);
        doThrow(new IllegalStateException("Simulated credit write failure")).when(credits).save(any(PayoutCreditEntity.class));
        assertThrows(IllegalStateException.class, () -> integration.credit("failure-ref", "PAY9001", "CUS1001", new BigDecimal("350.00")));
        assertEquals(new BigDecimal("2450.00"), wallets.primaryWallet().balance());
        assertEquals(new BigDecimal("2450.00"), persistence.load().walletBalance());
        assertEquals(0, credits.count());
        assertTrue(integration.transactions(false).isEmpty());
    }
    @Test void failedCompletionRestoresPendingRequestAndItsReservation() {
        var wallets = new WalletDemoState();
        var state = new BankingDemoState(wallets, persistence);
        var request = state.submit(state.prepareReview("bank-1", "250.00").token());
        doThrow(new IllegalStateException("Simulated completion write failure")).when(metadata).save(any(BankingMetadataEntity.class));
        assertThrows(IllegalStateException.class, () -> state.complete(request.id()));
        assertEquals("Pending", requests.findById(request.id()).orElseThrow().getStatus());
        assertEquals(new BigDecimal("2450.00"), wallets.primaryWallet().balance());
        assertEquals(new BigDecimal("250.00"), state.getReserved());
        assertEquals(new BigDecimal("2200.00"), state.getAvailable());
    }
}
