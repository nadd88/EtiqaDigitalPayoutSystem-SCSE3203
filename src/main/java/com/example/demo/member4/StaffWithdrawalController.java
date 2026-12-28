package com.example.demo.member4;

import com.example.demo.DemoIntegration;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Staff-only classroom processing. No external payment or bank connection. */
@Controller
@RequestMapping("/banking-admin/withdrawals")
public class StaffWithdrawalController {
    private final DemoIntegration integration;
    public StaffWithdrawalController(DemoIntegration integration) { this.integration = integration; }
    @GetMapping
    String list(@RequestParam(defaultValue="All") String status, Model model) {
        if (!Set.of("All","Pending","Completed","Cancelled","Rejected").contains(status)) status="All";
        var banking=integration.banking();
        synchronized (banking) {
            model.addAttribute("requests", banking.history(status, ""));
            model.addAttribute("available", banking.getAvailable());
            model.addAttribute("reserved", banking.getReserved());
        }
        model.addAttribute("filter", status);
        model.addAttribute("statuses", new String[]{"All","Pending","Completed","Cancelled","Rejected"});
        return "banking/staff-withdrawals";
    }
    @PostMapping("/{id}/{action:complete|reject}")
    String process(@PathVariable String id, @PathVariable String action, @RequestParam(defaultValue="") String reason, RedirectAttributes flash) {
        var banking=integration.banking();
        synchronized (banking) {
            if (banking.request(id)==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Withdrawal request not found");
            try {
                boolean changed=action.equals("complete") ? banking.complete(id) : banking.reject(id, reason);
                flash.addFlashAttribute("notice", changed
                    ? (action.equals("complete") ? "Simulation completed. The reserved amount was deducted from the demo wallet. No bank transfer was made." : "Request rejected. Reserved funds were released.")
                    : "This request has already been handled. Its balance was not changed.");
            } catch (IllegalArgumentException error) { flash.addFlashAttribute("error", error.getMessage()); }
        }
        return "redirect:/banking-admin/withdrawals";
    }
}
