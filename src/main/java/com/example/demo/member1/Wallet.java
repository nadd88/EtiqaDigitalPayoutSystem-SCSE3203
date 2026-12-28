package com.example.demo.member1;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A customer eMoney wallet in the Member 1 progress demo. */
public record Wallet(String id, String customerName, String email, String currency,
                     BigDecimal balance, BigDecimal reservedFunds, String status, LocalDate lastUpdated) {
    public BigDecimal availableFunds() { return balance.subtract(reservedFunds); }
    public int availablePercentage() {
        return balance.signum() == 0 ? 0 : availableFunds().multiply(BigDecimal.valueOf(100)).divide(balance, 0, java.math.RoundingMode.HALF_UP).intValue();
    }
    public Wallet update(String customerName, String email, String currency) {
        return new Wallet(id, customerName, email, currency, balance, reservedFunds, status, LocalDate.now());
    }
    public Wallet deactivate() { return new Wallet(id, customerName, email, currency, balance, reservedFunds, "Inactive", LocalDate.now()); }
}
