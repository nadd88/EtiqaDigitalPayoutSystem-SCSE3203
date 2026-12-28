package com.example.demo.member4.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="withdrawal_requests")
public class WithdrawalEntity {
    @Id private String id;
    private String accountId;
    private String bank;
    private String holder;
    private String maskedNumber;
    @Column(precision=19, scale=2) private BigDecimal amount;
    private String status;
    private LocalDateTime submittedAt;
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
    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getBank() { return bank; }
    public String getHolder() { return holder; }
    public String getMaskedNumber() { return maskedNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
}
