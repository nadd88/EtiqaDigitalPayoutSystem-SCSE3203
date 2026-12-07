
package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CustomerController {

    @GetMapping("/transactions/customer")
    public String customerDashboard() {
        return "transaction/customer/dashboard";
    }

    @GetMapping("/transactions/customer/history")
    public String transactionHistory() {
        return "transaction/customer/history";
    }

    // Keep existing links working; Member 4 owns the full withdrawal page flow.
    @GetMapping("/transactions/customer/withdrawal")
    public String withdrawalRequest() {
        return "redirect:/banking/withdrawals/new";
    }
}
