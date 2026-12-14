package com.example.demo;

import com.example.demo.member1.WalletDemoState;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;
import java.util.List;

@ControllerAdvice(annotations = Controller.class)
public class DemoPortalAdvice {
    private final DemoIntegration integration;
    private final WalletDemoState wallets;
    public DemoPortalAdvice(DemoIntegration integration, WalletDemoState wallets) { this.integration = integration; this.wallets = wallets; }
    @ModelAttribute
    void portal(Model model, Authentication auth) {
        boolean staff = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        boolean customer = auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"));
        model.addAttribute("demoStaff",staff);
        model.addAttribute("demoSignedIn",staff || customer);
        model.addAttribute("integratedTransactions",staff || customer ? integration.transactions(staff) : List.of());
        if(customer) model.addAttribute("demoWallet",wallets.primaryWallet());
    }
}
