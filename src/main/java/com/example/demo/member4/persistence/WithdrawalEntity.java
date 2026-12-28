package com.example.demo.member4.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="withdrawal_requests")
public class WithdrawalEntity {
    @Id private String id;
    // Historical ID remains even if a saved payout destination is removed.
    private String accountId;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="linked_account_id")
    private BankAccountEntity linkedAccount;
    private String bank;
    private String holder;
    private String maskedNumber;
    @Column(precision=19, scale=2) private BigDecimal amount;
    private String status;
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;
    @Column(length=200) private String statusNote;
    protected WithdrawalEntity() {}
    public WithdrawalEntity(String id, String accountId, String bank, String holder, String maskedNumber, BigDecimal amount, String status, LocalDateTime submittedAt) {
        this.id = id;
        this.accountId = accountId;
        this.bank = bank;
        this.holder = holder;
        this.maskedNumber = maskedNumber;
        this.amount = amount;
        this.status = status;
        this.submittedAt = submittedAt;
    }
    public void setAudit(LocalDateTime updatedAt, String statusNote) { this.updatedAt=updatedAt; this.statusNote=statusNote; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getStatusNote() { return statusNote; }
    public void setLinkedAccount(BankAccountEntity account) { this.linkedAccount = account; }
    public BankAccountEntity getLinkedAccount() { return linkedAccount; }
    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getBank() { return bank; }
    public String getHolder() { return holder; }
    public String getMaskedNumber() { return maskedNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
}
