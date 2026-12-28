package com.example.demo.member4;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BankingDemoStateTests {
    private BankAccountForm form(String number) {
        var form = new BankAccountForm(); form.setBank("Public Bank"); form.setHolder("Alex Morgan");
        form.setNumber(number); form.setNickname("Demo"); return form;
    }
    @Test void accountCrudPreservesOneDefaultAndPreventsDuplicates() {
        var demo = new BankingDemoState();
        var form = form("123456789012"); form.setDefaultAccount(true);
        var created = demo.saveAccount(null,form);
        assertEquals(3,demo.getAccounts().size());
        assertEquals(1,demo.getAccounts().stream().filter(BankAccount::defaultAccount).count());
        assertNotNull(demo.validateAccount(null,form));
        form.setNickname("Updated"); demo.saveAccount(created.id(),form);
        assertEquals("Updated",demo.account(created.id()).nickname());
        assertTrue(demo.removeAccount(created.id()));
        assertEquals(1,demo.getAccounts().stream().filter(BankAccount::defaultAccount).count());
    }
    @Test void moneyValidationRejectsNonPositiveNonFiniteOverPrecisionAndOverBalance() {
        var demo = new BankingDemoState();
        for (String amount : new String[]{"0","-1","NaN","Infinity","1.001","1e2","2450.01","","9999999999999999999"})
            assertNotNull(demo.validateWithdrawal("bank-1",amount),amount);
        assertNull(demo.validateWithdrawal("bank-1","0.01"));
        assertNull(demo.validateWithdrawal("bank-1","2450.00"));
        assertNotNull(demo.validateWithdrawal("not-owned","10"));
    }
    @Test void pendingFundsAreReservedAndCancellationReleasesThemExactlyOnce() {
        var demo = new BankingDemoState();
        var review = demo.prepareReview("bank-1","250");
        var request = demo.submit(review.token());
        assertEquals(new BigDecimal("2200.00"),demo.getAvailable());
        assertEquals(new BigDecimal("250.00"),demo.getReserved());
        assertNotNull(demo.validateWithdrawal("bank-2","2200.01"));
        assertFalse(demo.removeAccount("bank-1"));
        var edit = BankAccountForm.from(demo.account("bank-1")); edit.setNumber("9988776655");
        assertNotNull(demo.validateAccount("bank-1",edit));
        assertThrows(IllegalArgumentException.class,() -> demo.submit(review.token()));
        assertTrue(demo.cancel(request.id())); assertFalse(demo.cancel(request.id()));
        assertEquals(new BigDecimal("2450.00"),demo.getAvailable());
        assertTrue(demo.removeAccount("bank-1"));
        assertEquals("•••• 4821",demo.request(request.id()).maskedNumber());
    }
    @Test void accountChangesInvalidateAnUnsubmittedReview() {
        var demo = new BankingDemoState(); var review = demo.prepareReview("bank-1","10");
        demo.removeAccount("bank-1");
        assertThrows(IllegalArgumentException.class,() -> demo.submit(review.token()));
    }
    @Test void removingEveryAccountLeavesUsableEmptyStateAndNewDefault() {
        var demo = new BankingDemoState(); demo.removeAccount("bank-1"); demo.removeAccount("bank-2");
        assertTrue(demo.getAccounts().isEmpty()); assertTrue(demo.saveAccount(null,form("12345678")).defaultAccount());
    }

    @Test void reviewSnapshotsCannotBeReplayedOrSubmittedAfterAccountChangesOrReset() throws Exception {
        var state = new BankingDemoState();
        var review = state.createReview("bank-1", "25");
        try (var bytes = new java.io.ByteArrayOutputStream(); var out = new java.io.ObjectOutputStream(bytes)) {
            out.writeObject(review); out.flush();
            try (var in = new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))) {
                assertEquals(review, in.readObject());
            }
        }
        var first = state.submit(review, review.token());
        assertThrows(IllegalArgumentException.class, () -> state.submit(review, review.token()));
        state.cancel(first.id());
        var changed = state.createReview("bank-1", "25");
        var form = BankAccountForm.from(state.account("bank-1")); form.setNumber("987654321012");
        state.saveAccount("bank-1", form);
        assertThrows(IllegalArgumentException.class, () -> state.submit(changed, changed.token()));
        var resetDraft = state.createReview("bank-1", "25");
        state.resetSample();
        assertThrows(IllegalArgumentException.class, () -> state.submit(resetDraft, resetDraft.token()));
    }
    @Test void simulatedCompletionAndRehearsalResetDoNotReuseReferencesOrDuplicateMoney() {
        var state = new BankingDemoState();
        var request = state.submit(state.prepareReview("bank-1", "250").token());
        assertTrue(state.complete(request.id())); assertFalse(state.complete(request.id()));
        assertFalse(state.cancel(request.id()));
        assertEquals(new BigDecimal("2200.00"), state.getAvailable());
        assertEquals(new BigDecimal("0"), state.getReserved());
        state.resetSample(); state.resetSample();
        assertEquals(new BigDecimal("2450.00"), state.getAvailable());
        var next = state.submit(state.prepareReview("bank-1", "100").token());
        assertNotEquals(request.id(), next.id());
        assertThrows(IllegalArgumentException.class, () -> state.reject(next.id(), ""));
        assertEquals(new BigDecimal("100.00"), state.getReserved());
        assertTrue(state.reject(next.id(), "Please review the account details"));
        assertEquals("Please review the account details", state.request(next.id()).statusNote());
        assertEquals(new BigDecimal("2450.00"), state.getAvailable());
    }
}
