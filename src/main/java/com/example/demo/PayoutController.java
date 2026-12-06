package com.example.demo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PayoutController {

    @GetMapping("/payouts/admin")
    public String adminPayouts() {
        return "payout/admin/payouts";
    }

    @GetMapping("/payouts/admin/record")
    public String recordPayout() {
        return "payout/admin/record-payout";
    }

    @GetMapping("/payouts/customer")
    public String customerPayouts() {
        return "payout/customer/payouts";
    }
}
