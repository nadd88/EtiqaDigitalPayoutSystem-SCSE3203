package com.example.demo.member1;

public class WalletForm {
    private String customerName = "";
    private String email = "";
    private String currency = "MYR";
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName == null ? "" : customerName.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? "" : email.trim(); }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency == null ? "" : currency.trim(); }
    public static WalletForm from(Wallet wallet) {
        var form = new WalletForm(); form.setCustomerName(wallet.customerName());
        form.setEmail(wallet.email()); form.setCurrency(wallet.currency()); return form;
    }
}
