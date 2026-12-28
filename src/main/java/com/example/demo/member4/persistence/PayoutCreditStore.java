package com.example.demo.member4.persistence;

import com.example.demo.member4.BankingDemoState;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PayoutCreditStore {
    private final PayoutCreditRepository credits;
    private final BankingPersistenceService banking;
    public PayoutCreditStore(PayoutCreditRepository credits, BankingPersistenceService banking) { this.credits=credits; this.banking=banking; }
    @Transactional(readOnly=true)
    public List<PayoutCreditEntity> load() { return credits.findAll(); }
    @Transactional
    public void record(PayoutCreditEntity credit, BankingDemoState.Snapshot snapshot) {
        if (credits.existsById(credit.getReference()) || credits.existsByPayoutId(credit.getPayoutId())) throw new IllegalArgumentException("This payout has already been credited.");
        banking.save(snapshot);
        credits.save(credit);
    }
}
