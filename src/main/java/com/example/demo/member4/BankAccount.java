package com.example.demo.member4;

/** A fictional payout destination for the Phase 1 demo, not a verified bank connection. */
public record BankAccount(String id, String bank, String holder, String number,
                          String nickname, boolean defaultAccount) implements java.io.Serializable {
    public String getId() { return id; }
    public String getBank() { return bank; }
    public String getHolder() { return holder; }
    public String getNumber() { return number; }
    public String getNickname() { return nickname; }
    public boolean isDefaultAccount() { return defaultAccount; }
    public String getMaskedNumber() { return "•••• " + number.substring(number.length() - 4); }
}
