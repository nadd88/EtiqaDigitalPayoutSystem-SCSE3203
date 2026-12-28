package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login/customer")
    public String customerLogin(org.springframework.security.core.Authentication auth) {
        if (hasRole(auth, "ROLE_CUSTOMER")) return "redirect:/transactions/customer";
        return "login/customer";
    }

    @GetMapping("/login/admin")
    public String adminLogin(org.springframework.security.core.Authentication auth) {
        if (hasRole(auth, "ROLE_STAFF")) return "redirect:/transactions/admin";
        return "login/admin";
    }
    private boolean hasRole(org.springframework.security.core.Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
    }
}
