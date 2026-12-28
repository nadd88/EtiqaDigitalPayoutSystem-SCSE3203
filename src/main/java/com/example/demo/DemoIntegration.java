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
    private final Map<String, Entry> payouts = new LinkedHashMap<>();
    public DemoIntegration(WalletDemoState wallets) { this(wallets, null, false); }
    @org.springframework.beans.factory.annotation.Autowired
    public DemoIntegration(WalletDemoState wallets,
            com.example.demo.member4.persistence.BankingPersistenceService persistence,
            @org.springframework.beans.factory.annotation.Value("${etiqa.banking.persistence-enabled:true}") boolean enabled) {
        this.wallets = wallets;
        this.banking = new BankingDemoState(wallets, enabled ? persistence : null);
    }
    public BankingDemoState banking() { return banking; }
    public record Event(String status, String at, String remark) {}
    public record Entry(String id, String customerId, String type, BigDecimal amount, String date, String time,
                        String status, String description, String createdAt, String lastUpdated,
                        String voidReason, String voidedAt, List<Event> history, boolean integrated) {}
    public synchronized Entry credit(String reference, String payoutId, String customerId, BigDecimal amount) {
        if(reference == null || reference.length() > 120 || payoutId == null || !payoutId.matches("PAY[0-9]{1,12}") ||
                customerId == null || amount == null || amount.signum() <= 0 || amount.scale() > 2 ||
                amount.compareTo(new BigDecimal("1000000")) > 0) throw new IllegalArgumentException("Invalid demo payout.");
        Entry prior = payouts.get(reference);
        if(prior != null) {
            if (!prior.customerId().equals(customerId) || prior.amount().compareTo(amount) != 0)
                throw new IllegalArgumentException("This demo payout reference was already used.");
            return prior;
        }
        String id = "PAYOUT-" + payoutId;
        String base = id;
        int index = 2;
        while(payouts.values().stream().map(Entry::id).toList().contains(id)) id = base + "-" + index++;
        wallets.creditSample(customerId, amount);
        banking.flushPersistence();
        var now = LocalDateTime.now();
        Entry result = entry(id, customerId, "payout", amount, "completed", "Simulated wallet credit from " + payoutId, now);
        payouts.put(reference, result);
        return result;
    }
    private static Entry entry(String id, String customerId, String type, BigDecimal amount, String status, String description, LocalDateTime date) {
        String at = date.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new Entry(id, customerId, type, amount, date.toLocalDate().toString(), date.format(DateTimeFormatter.ofPattern("HH:mm")),
                status, description, at, at, "", "", List.of(new Event(status, at, description)), true);
    }
    public List<Entry> transactions(boolean staff) {
        List<Entry> result;
        synchronized(this) { result = new ArrayList<>(payouts.values()); }
        if(!staff) result.removeIf(e -> !e.customerId().equals("CUS1001") && !e.customerId().equals("CUST2048"));
        synchronized(banking) {
            for(var req : banking.getRequests()) if(!req.id().equals("WD-1001"))
                result.add(entry("WITHDRAWAL-" + req.id(), "CUS1001", "withdrawal", req.amount(),
                        req.status().toLowerCase(Locale.ROOT), "Simulated bank withdrawal request", req.submittedAt()));
        }
        result.sort(Comparator.comparing(Entry::createdAt).reversed());
        return List.copyOf(result);
    }
}
