package com.example.demo.member1;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Fictional shared in-memory wallet records for the role-based class demo. */
@Component("walletDemoState")
public class WalletDemoState {
    private final Map<String, Wallet> wallets = new LinkedHashMap<>();
    public WalletDemoState() {
        wallets.put("EMW-2048", new Wallet("EMW-2048", "Alex Morgan", "alex.morgan@example.test", "MYR", new BigDecimal("2450.00"), new BigDecimal("0.00"), "Active", java.time.LocalDate.of(2026, 11, 6)));
        wallets.put("EMW-3192", new Wallet("EMW-3192", "Jamie Lee", "jamie.lee@example.test", "MYR", new BigDecimal("780.50"), new BigDecimal("0.00"), "Active", java.time.LocalDate.of(2026, 11, 12)));
    }
    public synchronized List<Wallet> getWallets() { return List.copyOf(wallets.values()); }
    public synchronized List<Wallet> getWalletsFor(String email) { return wallets.values().stream().filter(wallet -> wallet.email().equalsIgnoreCase(email)).toList(); }
    public synchronized Wallet wallet(String id) { return wallets.get(id); }
    public synchronized boolean owns(String id, String email) { var wallet = wallets.get(id); return wallet != null && wallet.email().equalsIgnoreCase(email); }
    public synchronized Wallet create(WalletForm form) {
        var wallet = new Wallet("EMW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT), form.getCustomerName(), form.getEmail(), form.getCurrency(), BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), "Active", java.time.LocalDate.now());
        wallets.put(wallet.id(), wallet); return wallet;
    }
    public synchronized Wallet update(String id, WalletForm form) {
        var updated = wallet(id).update(form.getCustomerName(), form.getEmail(), form.getCurrency());
        wallets.put(id, updated); return updated;
    }
    public synchronized void deactivate(String id) { wallets.put(id, wallet(id).deactivate()); }
    public String validate(WalletForm form) {
        if (form.getCustomerName().isBlank() || form.getCustomerName().length() > 80) return "Enter a customer name of 1–80 characters.";
        if (form.getEmail().length() > 120 || !form.getEmail().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) return "Enter a valid email address (demo format).";
        if (!List.of("MYR", "USD", "SGD").contains(form.getCurrency())) return "Select a supported currency.";
        return null;
    }

    /** Restore only the primary classroom wallet's persisted banking balance on startup. */
    public synchronized void restoreBankingSample(BigDecimal balance, BigDecimal reserved) {
        if (balance.signum() < 0 || reserved.signum() < 0 || reserved.compareTo(balance) > 0)
            throw new IllegalArgumentException("Invalid saved demo balance.");
        Wallet w = primaryWallet();
        wallets.put(w.id(), new Wallet(w.id(), w.customerName(), w.email(), w.currency(), balance,
                reserved, w.status(), java.time.LocalDate.now()));
    }

    // Classroom-only shared balances. No external payment or banking connection.
    public synchronized Wallet primaryWallet() { return wallets.get("EMW-2048"); }
    public synchronized Wallet linkedWallet(String customerId) {
        return switch (customerId) {
            case "CUS1001", "CUST2048" -> wallets.get("EMW-2048");
            case "CUS1002" -> wallets.get("EMW-3192");
            default -> null;
        };
    }
    public synchronized void creditSample(String customerId, BigDecimal amount) {
        Wallet w = linkedWallet(customerId);
        if (w == null || !w.status().equals("Active") || !w.currency().equals("MYR"))
            throw new IllegalArgumentException("No active MYR demo wallet is linked to this customer.");
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2)
            throw new IllegalArgumentException("Enter a valid demo amount.");
        wallets.put(w.id(), new Wallet(w.id(), w.customerName(), w.email(), w.currency(),
                w.balance().add(amount), w.reservedFunds(), w.status(), java.time.LocalDate.now()));
    }
    public synchronized boolean canReserveSample(BigDecimal amount) {
        Wallet w = primaryWallet();
        return w.status().equals("Active") && w.currency().equals("MYR") &&
                amount.signum() > 0 && w.availableFunds().compareTo(amount) >= 0;
    }
    public synchronized void reserveSample(BigDecimal amount) {
        if (!canReserveSample(amount)) throw new IllegalArgumentException("Insufficient available sample wallet balance or wallet is inactive.");
        Wallet w = primaryWallet();
        wallets.put(w.id(), new Wallet(w.id(), w.customerName(), w.email(), w.currency(), w.balance(),
                w.reservedFunds().add(amount), w.status(), java.time.LocalDate.now()));
    }
    public synchronized void restoreSampleWallet(Wallet wallet) { wallets.put(wallet.id(), wallet); }
    public synchronized void settleSample(BigDecimal amount) {
        Wallet w = primaryWallet();
        if (!w.status().equals("Active") || !w.currency().equals("MYR") || amount.signum() <= 0 || w.reservedFunds().compareTo(amount) < 0 || w.balance().compareTo(amount) < 0)
            throw new IllegalArgumentException("The wallet cannot complete this request. Reject it to release the reservation.");
        wallets.put(w.id(), new Wallet(w.id(), w.customerName(), w.email(), w.currency(), w.balance().subtract(amount),
                w.reservedFunds().subtract(amount), w.status(), java.time.LocalDate.now()));
    }
    public synchronized void releaseSample(BigDecimal amount) {
        Wallet w = primaryWallet();
        if (amount.signum() < 0 || w.reservedFunds().compareTo(amount) < 0)
            throw new IllegalArgumentException("Invalid reservation release.");
        wallets.put(w.id(), new Wallet(w.id(), w.customerName(), w.email(), w.currency(), w.balance(),
                w.reservedFunds().subtract(amount), w.status(), java.time.LocalDate.now()));
    }
}
