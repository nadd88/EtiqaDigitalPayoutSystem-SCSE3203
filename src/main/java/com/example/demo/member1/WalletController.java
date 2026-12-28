package com.example.demo.member1;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Locale;
import java.util.Set;

@Controller
@RequestMapping("/wallets")
public class WalletController {
    private final WalletDemoState state;
    public WalletController(WalletDemoState state) { this.state = state; }

    @ModelAttribute
    void shared(Model model, Authentication authentication, jakarta.servlet.http.HttpServletRequest request) {
        model.addAttribute("section", request.getRequestURI().contains("/balance") || (authentication != null && authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"))) ? "wallet-balance" : "wallets");
        model.addAttribute("signedIn", authentication != null && authentication.isAuthenticated() && authentication.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ANONYMOUS")));
        model.addAttribute("staff", authentication != null && authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF")));
        model.addAttribute("username", authentication == null ? "" : authentication.getName());
    }

    private Wallet wallet(String id) {
        var wallet = state.wallet(id);
        if (wallet == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found");
        return wallet;
    }

    @GetMapping("/login")
    String login() { return "redirect:/login/customer"; }

    @GetMapping({"", "/"})
    @PreAuthorize("isAuthenticated()")
    String list(Authentication authentication, @RequestParam(defaultValue = "") String q,
                @RequestParam(defaultValue = "All") String status, Model model) {
        if (isStaff(authentication)) {
            if (!Set.of("All", "Active", "Inactive").contains(status)) status = "All";
            final String selectedStatus = status;
            var allWallets = state.getWallets();
            String search = q == null ? "" : q.trim();
            String needle = search.toLowerCase(Locale.ROOT);
            var wallets = allWallets.stream()
                .filter(wallet -> selectedStatus.equals("All") || wallet.status().equals(selectedStatus))
                .filter(wallet -> needle.isEmpty() || wallet.id().toLowerCase(Locale.ROOT).contains(needle)
                    || wallet.customerName().toLowerCase(Locale.ROOT).contains(needle)
                    || wallet.email().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
            model.addAttribute("wallets", wallets);
            model.addAttribute("query", search);
            model.addAttribute("statusFilter", selectedStatus);
            model.addAttribute("totalWallets", allWallets.size());
            model.addAttribute("activeWallets", allWallets.stream().filter(w -> w.status().equals("Active")).count());
            model.addAttribute("inactiveWallets", allWallets.stream().filter(w -> w.status().equals("Inactive")).count());
            return "wallets/list";
        }
        return "redirect:/wallets/balance";
    }

    @GetMapping("/balance")
    @PreAuthorize("hasAnyRole('STAFF', 'CUSTOMER')")
    String balance(Authentication authentication, Model model) {
        boolean staff = isStaff(authentication);
        var wallets = staff ? state.getWallets() : state.getWalletsFor(authentication.getName());
        model.addAttribute("wallets", wallets);
        model.addAttribute("hasWallets", !wallets.isEmpty());
        model.addAttribute("pageTitle", staff ? "Wallet Balance Overview" : "My Wallet Balance");
        return "wallets/balance";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('STAFF')")
    String createForm(Model model) { model.addAttribute("walletForm", new WalletForm()); model.addAttribute("editing", false); return "wallets/form"; }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    String details(@PathVariable String id, Authentication authentication, Model model) {
        var wallet = wallet(id);
        if (!isStaff(authentication) && !wallet.email().equalsIgnoreCase(authentication.getName())) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found");
        model.addAttribute("wallet", wallet);
        return "wallets/details";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('STAFF')")
    String edit(@PathVariable String id, Model model) {
        var wallet = wallet(id); model.addAttribute("walletForm", WalletForm.from(wallet)); model.addAttribute("wallet", wallet); model.addAttribute("editing", true);
        return "wallets/form";
    }

    @PostMapping("/save")
    @PreAuthorize("hasRole('STAFF')")
    String save(@RequestParam(required=false) String id, @ModelAttribute("walletForm") WalletForm form,
                Model model, RedirectAttributes flash) {
        if (id != null) wallet(id);
        String error = state.validate(form);
        if (error != null) {
            model.addAttribute("error", error); model.addAttribute("editing", id != null);
            if (id != null) model.addAttribute("wallet", wallet(id));
            return "wallets/form";
        }
        var saved = id == null ? state.create(form) : state.update(id, form);
        flash.addFlashAttribute("notice", id == null ? "Wallet created with a zero opening balance." : "Wallet information updated.");
        return "redirect:/wallets/" + saved.id();
    }

    @GetMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('STAFF')")
    String deactivatePage(@PathVariable String id, Model model) { model.addAttribute("wallet", wallet(id)); return "wallets/deactivate"; }

    @PostMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('STAFF')")
    String deactivate(@PathVariable String id, RedirectAttributes flash) {
        var wallet = wallet(id);
        if (!wallet.status().equals("Active")) flash.addFlashAttribute("error", "This wallet is already inactive.");
        else { state.deactivate(id); flash.addFlashAttribute("notice", "Wallet deactivated. The account record and balance were retained."); }
        return "redirect:/wallets/" + id;
    }

    private boolean isStaff(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
    }
}
