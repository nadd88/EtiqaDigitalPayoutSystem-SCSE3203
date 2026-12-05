package com.example.demo.member4;

/** Form fields are separate from the display model to keep binding explicit. */
public class BankAccountForm {
    private String bank = "";
    private String holder = "";
    private String number = "";
    private String nickname = "";
    private boolean defaultAccount;
    public String getBank() { return bank; }
    public void setBank(String value) { bank = value == null ? "" : value.trim(); }
    public String getHolder() { return holder; }
    public void setHolder(String value) { holder = value == null ? "" : value.trim(); }
    public String getNumber() { return number; }
    public void setNumber(String value) { number = value == null ? "" : value.trim(); }
    public String getNickname() { return nickname; }
    public void setNickname(String value) { nickname = value == null ? "" : value.trim(); }
    public boolean isDefaultAccount() { return defaultAccount; }
    public void setDefaultAccount(boolean value) { defaultAccount = value; }
    public static BankAccountForm from(BankAccount account) {
        var form = new BankAccountForm();
        form.setBank(account.bank()); form.setHolder(account.holder());
        form.setNumber(account.number()); form.setNickname(account.nickname());
        form.setDefaultAccount(account.defaultAccount());
        return form;
    }
}
