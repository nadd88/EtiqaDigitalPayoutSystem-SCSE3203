package com.example.demo;

import com.example.demo.member1.WalletDemoState;
import com.example.demo.member4.BankingDemoState;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.stereotype.Service;

/** Shared fictional records for the Phase 1 presentation; intentionally not a payment service. */
@Service
public class DemoIntegration {
    private final WalletDemoState wallets;
    private final BankingDemoState banking;
    private final com.example.demo.member4.persistence.PayoutCreditStore creditStore;
    private final Map<String, String> payoutIds = new LinkedHashMap<>();
    private final Map<String, Entry> payouts = new LinkedHashMap<>();
    public DemoIntegration(WalletDemoState wallets) { this(wallets, null, null, false); }
    @org.springframework.beans.factory.annotation.Autowired
    public DemoIntegration(WalletDemoState wallets,
            com.example.demo.member4.persistence.BankingPersistenceService persistence,
            com.example.demo.member4.persistence.PayoutCreditStore creditStore,
            @org.springframework.beans.factory.annotation.Value("${etiqa.banking.persistence-enabled:true}") boolean enabled) {
        this.wallets = wallets;
        this.banking = new BankingDemoState(wallets, enabled ? persistence : null);
        this.creditStore = enabled ? creditStore : null;
        if (this.creditStore != null) for (var saved : this.creditStore.load()) {
            payouts.put(saved.getReference(), entry(saved.getTransactionId(), saved.getCustomerId(), "payout", saved.getAmount(), "completed", "Simulated wallet credit from " + saved.getPayoutId(), saved.getCreditedAt()));
            payoutIds.put(saved.getReference(), saved.getPayoutId());
            // The primary balance is restored from metadata; the second classroom wallet starts from its seed.
            if (saved.getCustomerId().equals("CUS1002")) wallets.creditSample(saved.getCustomerId(), saved.getAmount());
        }
    }
    public BankingDemoState banking() { return banking; }
    public record Event(String status, String at, String remark) {}
    public record Entry(String id, String customerId, String type, BigDecimal amount, String date, String time,
                        String status, String description, String createdAt, String lastUpdated,
                        String voidReason, String voidedAt, List<Event> history, boolean integrated) {
        public Entry { history = List.copyOf(history); }
    }
    public synchronized Entry credit(String reference, String payoutId, String customerId, BigDecimal amount) {
        if(reference == null || reference.isBlank() || reference.length() > 120 || payoutId == null || !payoutId.matches("PAY[0-9]{1,12}") ||
                customerId == null || amount == null || amount.signum() <= 0 || amount.scale() > 2 ||
                amount.compareTo(new BigDecimal("1000000")) > 0) throw new IllegalArgumentException("Invalid demo payout.");
        Entry prior = payouts.get(reference);
        if(prior != null) {
            if (!Objects.equals(payoutIds.get(reference), payoutId) || !prior.customerId().equals(customerId) || prior.amount().compareTo(amount) != 0)
                throw new IllegalArgumentException("This demo payout reference was already used.");
            return prior;
        }
        if (payoutIds.containsValue(payoutId)) throw new IllegalArgumentException("This payout ID has already been credited. Its amount was not added again.");
        String id = "PAYOUT-" + payoutId;
        String base = id;
        int index = 2;
        while(payouts.values().stream().map(Entry::id).toList().contains(id)) id = base + "-" + index++;
        synchronized (banking) {
            var before = wallets.linkedWallet(customerId);
            var now = LocalDateTime.now();
            Entry result = entry(id, customerId, "payout", amount, "completed", "Simulated wallet credit from " + payoutId, now);
            wallets.creditSample(customerId, amount);
            try {
                if (creditStore != null) creditStore.record(new com.example.demo.member4.persistence.PayoutCreditEntity(reference, id, payoutId, customerId, amount, now), banking.snapshot());
                else banking.flushPersistence();
            } catch (RuntimeException failure) {
                wallets.restoreSampleWallet(before);
                throw failure;
            }
            payouts.put(reference, result);
            payoutIds.put(reference, payoutId);
            return result;
        }
    }
    private static Entry entry(String id, String customerId, String type, BigDecimal amount, String status, String description, LocalDateTime date) {
        String at = date.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new Entry(id, customerId, type, amount, date.toLocalDate().toString(), date.format(DateTimeFormatter.ofPattern("HH:mm")),
                status, description, at, at, "", "", List.of(new Event(status, at, description)), true);
    }
    private static Entry withdrawalEntry(com.example.demo.member4.WithdrawalRequest req) {
        var base = entry("WITHDRAWAL-" + req.id(), "CUS1001", "withdrawal", req.amount(), req.status().toLowerCase(Locale.ROOT), "Simulated bank withdrawal request", req.submittedAt());
        var events = new ArrayList<Event>();
        events.add(new Event("pending", base.createdAt(), "Request recorded; funds reserved."));
        if (!req.isPending()) events.add(new Event(base.status(), req.updatedAt().toString(), req.statusNote()));
        return new Entry(base.id(), base.customerId(), base.type(), base.amount(), base.date(), base.time(), base.status(),
                base.description(), base.createdAt(), req.updatedAt().toString(), "", "", events, true);
    }
    public List<Entry> transactions(boolean staff) {
        List<Entry> result;
        synchronized(this) { result = new ArrayList<>(payouts.values()); }
        if(!staff) result.removeIf(e -> !e.customerId().equals("CUS1001") && !e.customerId().equals("CUST2048"));
        synchronized(banking) {
            for(var req : banking.getRequests()) if(!req.id().equals("WD-1001"))
                result.add(withdrawalEntry(req));
        }
        result.sort(Comparator.comparing(Entry::createdAt).reversed());
        return List.copyOf(result);
    }
}
