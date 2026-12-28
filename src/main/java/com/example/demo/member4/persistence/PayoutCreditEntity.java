package com.example.demo.member4.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="payout_credits")
public class PayoutCreditEntity {
    @Id @Column(length=120) private String reference;
    private String transactionId;
    @Column(unique=true) private String payoutId;
    private String customerId;
    @Column(precision=19, scale=2) private BigDecimal amount;
    private LocalDateTime creditedAt;
    protected PayoutCreditEntity() {}
    public PayoutCreditEntity(String reference, String transactionId, String payoutId, String customerId, BigDecimal amount, LocalDateTime creditedAt) {
        this.reference=reference; this.transactionId=transactionId; this.payoutId=payoutId; this.customerId=customerId; this.amount=amount; this.creditedAt=creditedAt;
    }
    public String getReference() { return reference; }
    public String getTransactionId() { return transactionId; }
    public String getPayoutId() { return payoutId; }
    public String getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getCreditedAt() { return creditedAt; }
}
