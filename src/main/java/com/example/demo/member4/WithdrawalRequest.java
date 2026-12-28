package com.example.demo.member4;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Stores a snapshot so account edits/removal cannot rewrite request history. */
public record WithdrawalRequest(String id, String accountId, String bank, String holder,
                                String maskedNumber, BigDecimal amount, String status,
                                LocalDateTime submittedAt, LocalDateTime updatedAt, String statusNote) {
    public WithdrawalRequest {
        updatedAt = updatedAt == null ? submittedAt : updatedAt;
        statusNote = statusNote == null ? "" : statusNote;
    }
    public WithdrawalRequest(String id, String accountId, String bank, String holder, String maskedNumber,
                             BigDecimal amount, String status, LocalDateTime submittedAt) {
        this(id, accountId, bank, holder, maskedNumber, amount, status, submittedAt, submittedAt, "");
    }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getStatusNote() { return statusNote; }
    public String getDisplayUpdatedDate() { return updatedAt.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")); }
    public String getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getBank() { return bank; }
    public String getHolder() { return holder; }
    public String getMaskedNumber() { return maskedNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public boolean isPending() { return "Pending".equals(status); }
    public String getDisplayDate() { return submittedAt.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")); }
    public WithdrawalRequest complete() { return new WithdrawalRequest(id, accountId, bank, holder, maskedNumber, amount, "Completed", submittedAt, LocalDateTime.now(), "Simulated completion recorded by staff. No bank transfer was made."); }
    public WithdrawalRequest reject(String reason) { return new WithdrawalRequest(id, accountId, bank, holder, maskedNumber, amount, "Rejected", submittedAt, LocalDateTime.now(), reason); }
    public WithdrawalRequest cancel() {
        return new WithdrawalRequest(id, accountId, bank, holder, maskedNumber, amount, "Cancelled", submittedAt, LocalDateTime.now(), "Cancelled by customer; reserved funds released.");
    }
}
