package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    @GetMapping("/login/customer")
    public String customerLogin() {
        return "login/customer";
    }

    @GetMapping("/login/admin")
    public String adminLogin() {
        return "login/admin";
    }
}
