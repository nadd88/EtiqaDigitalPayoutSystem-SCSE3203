package com.example.demo.member4.persistence;

import com.example.demo.member4.*;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Week 11 repository boundary for the single fictional customer used by this demo. */
@Service
public class BankingPersistenceService {
    private final BankAccountRepository accounts;
    private final WithdrawalRepository requests;
    private final BankingMetadataRepository metadata;
    public BankingPersistenceService(BankAccountRepository accounts, WithdrawalRepository requests, BankingMetadataRepository metadata) {
        this.accounts = accounts; this.requests = requests; this.metadata = metadata;
    }
    @Transactional(readOnly=true)
    public BankingDemoState.Snapshot load() {
        var saved = metadata.findById("alex-demo").orElse(null);
        if (saved == null) return null;
        var banks = accounts.findAll().stream().sorted(Comparator.comparingInt(BankAccountEntity::getPosition))
            .map(a -> new BankAccount(a.getId(), a.getBank(), a.getHolder(), a.getAccountNumber(), a.getNickname(), a.getDefaultAccount())).toList();
        var withdrawals = requests.findAll().stream().sorted(Comparator.comparing(WithdrawalEntity::getSubmittedAt))
            .map(r -> new WithdrawalRequest(r.getId(), r.getAccountId(), r.getBank(), r.getHolder(), r.getMaskedNumber(), r.getAmount(), r.getStatus(), r.getSubmittedAt(), r.getUpdatedAt(), r.getStatusNote())).toList();
        return new BankingDemoState.Snapshot(banks, withdrawals, saved.getNextReference(), saved.getWalletBalance(), saved.getReserved());
    }
    @Transactional(readOnly=true)
    public boolean hasPending(String accountId) {
        return requests.existsByLinkedAccount_IdAndStatus(accountId, "Pending");
    }
    @Transactional(readOnly=true)
    public List<WithdrawalRequest> history(String status, String accountId) {
        return requests.findHistory(status, accountId).stream()
            .map(r -> new WithdrawalRequest(r.getId(), r.getAccountId(), r.getBank(), r.getHolder(), r.getMaskedNumber(), r.getAmount(), r.getStatus(), r.getSubmittedAt(), r.getUpdatedAt(), r.getStatusNote())).toList();
    }
    @Transactional
    public void save(BankingDemoState.Snapshot snapshot) {
        // Reconcile deletions as well as inserts/updates. All three tables commit together.
        var ids = snapshot.accounts().stream().map(BankAccount::id).toList();
        var linkedAccounts = new java.util.HashMap<String, BankAccountEntity>();
        for (int i=0; i<snapshot.accounts().size(); i++) {
            var a = snapshot.accounts().get(i);
            linkedAccounts.put(a.id(), accounts.save(new BankAccountEntity(a.id(), a.bank(), a.holder(), a.number(), a.nickname(), a.defaultAccount(), i)));
        }
        var requestIds = snapshot.requests().stream().map(WithdrawalRequest::id).toList();
        requests.deleteAllById(requests.findAll().stream().map(WithdrawalEntity::getId).filter(id -> !requestIds.contains(id)).toList());
        requests.saveAll(snapshot.requests().stream().map(r -> {
            var row = new WithdrawalEntity(r.id(), r.accountId(), r.bank(), r.holder(), r.maskedNumber(), r.amount(), r.status(), r.submittedAt());
            row.setAudit(r.updatedAt(), r.statusNote());
            row.setLinkedAccount(linkedAccounts.get(r.accountId()));
            return row;
        }).toList());
        // Detach historical links before deleting accounts. No cascade deletes history.
        requests.flush();
        accounts.deleteAllById(accounts.findAll().stream().map(BankAccountEntity::getId).filter(id -> !ids.contains(id)).toList());
        metadata.save(new BankingMetadataEntity("alex-demo", snapshot.nextReference(), snapshot.walletBalance(), snapshot.reserved()));
    }
}
