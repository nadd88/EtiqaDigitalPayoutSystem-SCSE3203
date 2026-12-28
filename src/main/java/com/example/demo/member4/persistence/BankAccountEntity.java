package com.example.demo.member4.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="bank_accounts")
public class BankAccountEntity {
    @Id private String id;
    private String bank;
    private String holder;
    private String accountNumber;
    private String nickname;
    private boolean defaultAccount;
    private int position;
    protected BankAccountEntity() {}
    public BankAccountEntity(String id, String bank, String holder, String accountNumber, String nickname, boolean defaultAccount, int position) {
        this.id = id;
        this.bank = bank;
        this.holder = holder;
        this.accountNumber = accountNumber;
        this.nickname = nickname;
        this.defaultAccount = defaultAccount;
        this.position = position;
    }
    public String getId() { return id; }
    public String getBank() { return bank; }
    public String getHolder() { return holder; }
    public String getAccountNumber() { return accountNumber; }
    public String getNickname() { return nickname; }
    public boolean getDefaultAccount() { return defaultAccount; }
    public int getPosition() { return position; }
}
