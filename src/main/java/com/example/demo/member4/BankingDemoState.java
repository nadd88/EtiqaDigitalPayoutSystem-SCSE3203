package com.example.demo.member4;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Session-only demonstration data. No database, bank API or authentication is claimed.
 * Controllers synchronize on this object to keep demo mutations atomic within a session.
 * Replace this boundary with persistent services during Phase 2.
 */
public class BankingDemoState {
    public static final List<String> BANKS = List.of("Maybank", "CIMB Bank", "Public Bank", "RHB Bank", "Hong Leong Bank", "Bank Islam");
    private final Map<String, BankAccount> accounts = new LinkedHashMap<>();
    private final Map<String, WithdrawalRequest> requests = new LinkedHashMap<>();
    private final BigDecimal balance = new BigDecimal("2450.00");
    private final com.example.demo.member1.WalletDemoState sharedWallet;
    private Review review;
    private int nextReference = 1002;
    public BankingDemoState() { this(null); }
    public BankingDemoState(com.example.demo.member1.WalletDemoState sharedWallet) {
        this.sharedWallet = sharedWallet;
        seed();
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
    public boolean hasPending(String accountId) { return requests.values().stream().anyMatch(r -> r.accountId().equals(accountId) && r.isPending()); }

    public String validateAccount(String id, BankAccountForm form) {
        if (!BANKS.contains(form.getBank())) return "Select a bank from the list.";
        if (form.getHolder().isBlank() || form.getHolder().length() > 80) return "Enter an account holder name of 1–80 characters.";
        if (!form.getNumber().matches("[0-9]{8,18}")) return "Enter an account number with 8–18 digits, without spaces. This is demo format validation.";
        if (form.getNickname().length() > 35) return "Keep the nickname within 35 characters.";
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
    public Review prepareReview(String accountId, String amountText) {
        String error = validateWithdrawal(accountId, amountText);
        if (error != null) throw new IllegalArgumentException(error);
        review = new Review(UUID.randomUUID().toString(), account(accountId), new BigDecimal(amountText).setScale(2));
        return review;
    }
    public Review getReview() { return review; }
    public WithdrawalRequest submit(String token) {
        if (review == null || !review.token().equals(token)) throw new IllegalArgumentException("That review has expired or was already submitted. Please review a new request.");
        var current = review;
        String error = validateWithdrawal(current.account().id(),current.amount().toPlainString());
        if (error != null) throw new IllegalArgumentException(error);
        var request = new WithdrawalRequest("WD-" + nextReference++,current.account().id(),current.account().bank(),current.account().holder(),current.account().getMaskedNumber(),current.amount(),"Pending",LocalDateTime.now());
        if (sharedWallet != null) sharedWallet.reserveSample(request.amount());
        requests.put(request.id(),request);
        review = null;
        return request;
    }
    public boolean cancel(String id) {
        var request = requests.get(id);
        if (request == null || !request.isPending()) return false;
        if (sharedWallet != null) sharedWallet.releaseSample(request.amount());
        requests.put(id,request.cancel());
        return true;
    }
    public void resetSample() {
        if (sharedWallet != null) {
            BigDecimal reserved = requests.values().stream().filter(WithdrawalRequest::isPending).map(WithdrawalRequest::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (reserved.signum() > 0) sharedWallet.releaseSample(reserved);
        }
        accounts.clear(); requests.clear(); review = null; nextReference = 1002; seed();
    }
    public record Review(String token, BankAccount account, BigDecimal amount) {
        public String getToken() { return token; }
        public BankAccount getAccount() { return account; }
        public BigDecimal getAmount() { return amount; }
    }
}
