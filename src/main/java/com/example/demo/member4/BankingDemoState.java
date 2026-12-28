package com.example.demo.member4;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Classroom banking rules. Signed-in demo data is stored through the Week 11 JPA service.
 * In-memory constructors support isolated tests. Controllers synchronize mutations on this state.
 * No bank API or real payment processing is implemented.
 */
public final class BankingDemoState {
    public static final List<String> BANKS = List.of("Maybank", "CIMB Bank", "Public Bank", "RHB Bank", "Hong Leong Bank", "Bank Islam");
    private final Map<String, BankAccount> accounts = new LinkedHashMap<>();
    private final Map<String, WithdrawalRequest> requests = new LinkedHashMap<>();
    private BigDecimal balance = new BigDecimal("2450.00");
    private final com.example.demo.member1.WalletDemoState sharedWallet;
    private final com.example.demo.member4.persistence.BankingPersistenceService persistence;
    private Review review;
    private String reviewGeneration = UUID.randomUUID().toString();
    private final java.util.Set<String> usedReviewTokens = new java.util.HashSet<>();
    private int nextReference = 1002;
    public BankingDemoState() { this(null); }
    public BankingDemoState(com.example.demo.member1.WalletDemoState sharedWallet) {
        this(sharedWallet, null);
    }
    public BankingDemoState(com.example.demo.member1.WalletDemoState sharedWallet,
            com.example.demo.member4.persistence.BankingPersistenceService persistence) {
        this.sharedWallet = sharedWallet;
        this.persistence = persistence;
        var saved = persistence == null ? null : persistence.load();
        if (saved == null) { seed(); flushPersistence(); }
        else { restore(saved); flushPersistence(); }
    }
    private void seed() {
        accounts.put("bank-1", new BankAccount("bank-1", "Maybank", "Alex Morgan", "112233444821", "Everyday account", true));
        accounts.put("bank-2", new BankAccount("bank-2", "CIMB Bank", "Alex Morgan", "8001230934", "Savings", false));
        requests.put("WD-1001", new WithdrawalRequest("WD-1001", "bank-1", "Maybank", "Alex Morgan", "•••• 4821", new BigDecimal("100.00"), "Completed", LocalDateTime.of(2026,12,3,10,30)));
    }
    public List<BankAccount> getAccounts() { return List.copyOf(accounts.values()); }
    public List<WithdrawalRequest> getRequests() { return new ArrayList<>(requests.values()).reversed(); }
    public BigDecimal getReserved() { if(sharedWallet != null) return sharedWallet.primaryWallet().reservedFunds(); return requests.values().stream().filter(WithdrawalRequest::isPending).map(WithdrawalRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add); }
    public BigDecimal getAvailable() { return sharedWallet == null ? balance.subtract(getReserved()) : sharedWallet.primaryWallet().availableFunds(); }
    public BankAccount account(String id) { return accounts.get(id); }
    public WithdrawalRequest request(String id) { return requests.get(id); }
    public List<WithdrawalRequest> history(String status, String accountId) {
        if (persistence != null) return persistence.history(status, accountId);
        return getRequests().stream().filter(r -> status.equals("All") || r.status().equals(status))
            .filter(r -> accountId.isEmpty() || r.accountId().equals(accountId)).toList();
    }
    public boolean hasPending(String accountId) { if (persistence != null) return persistence.hasPending(accountId); return requests.values().stream().anyMatch(r -> r.accountId().equals(accountId) && r.isPending()); }

    public String validateAccount(String id, BankAccountForm form) {
        var fields = BankAccountValidator.fieldErrors(form);
        if (!fields.isEmpty()) return fields.values().iterator().next();
        if (accounts.values().stream().anyMatch(a -> !a.id().equals(id) && a.bank().equals(form.getBank()) && a.number().equals(form.getNumber()))) return "This bank account is already saved.";
        var original = accounts.get(id);
        if (original != null && hasPending(id) && (!original.bank().equals(form.getBank()) || !original.number().equals(form.getNumber()) || !original.holder().equals(form.getHolder()))) return "Bank details cannot change while a withdrawal is pending. You can still edit the nickname or default setting.";
        return null;
    }
    public BankAccount saveAccount(String id, BankAccountForm form) {
        String error = validateAccount(id, form);
        if (error != null) throw new IllegalArgumentException(error);
        boolean primary = form.isDefaultAccount() || accounts.isEmpty() || (accounts.containsKey(id) && accounts.get(id).defaultAccount());
        if (primary) accounts.replaceAll((key,a) -> new BankAccount(a.id(),a.bank(),a.holder(),a.number(),a.nickname(),false));
        String key = id == null ? UUID.randomUUID().toString() : id;
        var result = new BankAccount(key,form.getBank(),form.getHolder(),form.getNumber(),form.getNickname(),primary);
        accounts.put(key,result);
        review = null;
        flushPersistence();
        return result;
    }
    public boolean removeAccount(String id) {
        if (hasPending(id)) return false;
        BankAccount removed = accounts.remove(id);
        if (removed != null && removed.defaultAccount() && !accounts.isEmpty()) {
            var first = accounts.values().iterator().next();
            accounts.put(first.id(),new BankAccount(first.id(),first.bank(),first.holder(),first.number(),first.nickname(),true));
        }
        review = null;
        flushPersistence();
        return removed != null;
    }
    public String validateWithdrawal(String accountId, String amountText) {
        if (!accounts.containsKey(accountId)) return "Select a saved bank account.";
        if (amountText == null || !amountText.matches("[0-9]{1,9}(\\.[0-9]{1,2})?")) return "Enter a positive amount with up to two decimal places.";
        var amount = new BigDecimal(amountText);
        if (amount.signum() <= 0) return "The amount must be greater than zero.";
        if (sharedWallet != null && !sharedWallet.canReserveSample(amount)) return "Insufficient available sample wallet balance or wallet is inactive.";
        if (amount.compareTo(getAvailable()) > 0) return "This amount exceeds your available sample balance. Enter a smaller amount.";
        return null;
    }
    public Review createReview(String accountId, String amountText) {
        String error = validateWithdrawal(accountId, amountText);
        if (error != null) throw new IllegalArgumentException(error);
        return new Review(UUID.randomUUID().toString(), account(accountId), new BigDecimal(amountText).setScale(2), reviewGeneration);
    }
    public Review prepareReview(String accountId, String amountText) {
        review = createReview(accountId, amountText);
        return review;
    }
    public Review getReview() { return review; }
    public WithdrawalRequest submit(String token) { return submit(review, token); }
    public WithdrawalRequest submit(Review draft, String token) {
        if (draft == null || !draft.token().equals(token) || !draft.generation().equals(reviewGeneration) || usedReviewTokens.contains(token)) throw new IllegalArgumentException("That review has expired or was already submitted. Please review a new request.");
        var current = draft;
        if (!current.account().equals(account(current.account().id())))
            throw new IllegalArgumentException("The selected account has changed. Please review the withdrawal again.");
        String error = validateWithdrawal(current.account().id(),current.amount().toPlainString());
        if (error != null) throw new IllegalArgumentException(error);
        var request = new WithdrawalRequest("WD-" + nextReference++,current.account().id(),current.account().bank(),current.account().holder(),current.account().getMaskedNumber(),current.amount(),"Pending",LocalDateTime.now());
        if (sharedWallet != null) sharedWallet.reserveSample(request.amount());
        requests.put(request.id(),request);
        review = null;
        flushPersistence();
        usedReviewTokens.add(token);
        return request;
    }
    public boolean cancel(String id) {
        var request = requests.get(id);
        if (request == null || !request.isPending()) return false;
        if (sharedWallet != null) sharedWallet.releaseSample(request.amount());
        requests.put(id,request.cancel());
        flushPersistence();
        return true;
    }
    public boolean complete(String id) {
        var request = requests.get(id);
        if (request == null || !request.isPending()) return false;
        if (sharedWallet != null) sharedWallet.settleSample(request.amount());
        else balance = balance.subtract(request.amount());
        requests.put(id, request.complete());
        flushPersistence();
        return true;
    }
    public boolean reject(String id, String reason) {
        var request = requests.get(id);
        if (request == null || !request.isPending()) return false;
        if (reason == null || reason.isBlank() || reason.trim().length() > 200) throw new IllegalArgumentException("Enter a rejection reason of 1–200 characters.");
        if (sharedWallet != null) sharedWallet.releaseSample(request.amount());
        requests.put(id, request.reject(reason.trim()));
        flushPersistence();
        return true;
    }
    public void resetSample() {
        if (sharedWallet != null) {
            BigDecimal reserved = requests.values().stream().filter(WithdrawalRequest::isPending).map(WithdrawalRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (reserved.signum() > 0) sharedWallet.releaseSample(reserved);
        }
        var simulatedDebits = requests.values().stream().filter(r -> r.status().equals("Completed") && !r.id().equals("WD-1001"))
            .map(WithdrawalRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sharedWallet != null) sharedWallet.restoreBankingSample(sharedWallet.primaryWallet().balance().add(simulatedDebits), sharedWallet.primaryWallet().reservedFunds());
        else balance = balance.add(simulatedDebits);
        accounts.clear(); requests.clear(); review = null; reviewGeneration = UUID.randomUUID().toString(); usedReviewTokens.clear(); seed();
        flushPersistence();
    }
    public boolean isPersistent() { return persistence != null; }
    public Snapshot snapshot() {
        return new Snapshot(getAccounts(), List.copyOf(requests.values()), nextReference,
                sharedWallet == null ? balance : sharedWallet.primaryWallet().balance(), getReserved());
    }
    private void restore(Snapshot saved) {
        accounts.clear(); requests.clear(); review = null;
        reviewGeneration = UUID.randomUUID().toString(); usedReviewTokens.clear();
        saved.accounts().forEach(a -> accounts.put(a.id(), a));
        saved.requests().forEach(r -> requests.put(r.id(), r));
        nextReference = saved.nextReference();
        if (sharedWallet != null) sharedWallet.restoreBankingSample(saved.walletBalance(), saved.reserved());
        else balance = saved.walletBalance();
    }
    public void flushPersistence() {
        if (persistence == null) return;
        try { persistence.save(snapshot()); }
        catch (RuntimeException failure) {
            var saved = persistence.load();
            if (saved != null) restore(saved);
            throw failure;
        }
    }
    public record Snapshot(List<BankAccount> accounts, List<WithdrawalRequest> requests, int nextReference,
                           BigDecimal walletBalance, BigDecimal reserved) {
        public Snapshot { accounts=List.copyOf(accounts); requests=List.copyOf(requests); }
    }
    public record Review(String token, BankAccount account, BigDecimal amount, String generation) implements java.io.Serializable {
        public String getToken() { return token; }
        public BankAccount getAccount() { return account; }
        public BigDecimal getAmount() { return amount; }
    }
}
