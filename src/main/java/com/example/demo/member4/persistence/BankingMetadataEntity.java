package com.example.demo.member4.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="banking_metadata")
public class BankingMetadataEntity {
    @Id private String id;
    private int nextReference;
    @Column(precision=19, scale=2) private BigDecimal walletBalance;
    @Column(precision=19, scale=2) private BigDecimal reserved;
    protected BankingMetadataEntity() {}
    public BankingMetadataEntity(String id, int nextReference, BigDecimal walletBalance, BigDecimal reserved) {
        this.id = id;
        this.nextReference = nextReference;
        this.walletBalance = walletBalance;
        this.reserved = reserved;
    }
    public String getId() { return id; }
    public int getNextReference() { return nextReference; }
    public BigDecimal getWalletBalance() { return walletBalance; }
    public BigDecimal getReserved() { return reserved; }
}
