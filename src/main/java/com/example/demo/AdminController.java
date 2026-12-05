package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminController {

    @GetMapping("/transactions/admin")
    public String adminDashboard() {
        return "transaction/admin/dashboard";
    }

    @GetMapping("/transactions/admin/manage")
    public String transactions() {
        return "transaction/admin/transactions";
    }

    @GetMapping("/transactions/admin/record")
    public String recordTransaction() {
        return "transaction/admin/record";
    }

    @GetMapping("/transactions/admin/audit")
    public String auditHistory() {
        return "transaction/admin/audit";
    }
}
