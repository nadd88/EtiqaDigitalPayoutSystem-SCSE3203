package com.example.demo.member4;

import jakarta.servlet.http.HttpSession;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Member 4: server-rendered Thymeleaf page flow for the Phase 1 progress demo. */
@Controller
@RequestMapping("/banking")
public class BankingController {
    private final com.example.demo.DemoIntegration integration;
    private final BankAccountValidator validator;
    public BankingController(com.example.demo.DemoIntegration integration, BankAccountValidator validator) {
        this.integration = integration; this.validator = validator;
    }
    private BankingDemoState state(HttpSession session) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"))) return integration.banking();
        synchronized (session) {
            var state = (BankingDemoState) session.getAttribute("member4Demo");
            if (state == null) { state = new BankingDemoState(); session.setAttribute("member4Demo", state); }
            return state;
        }
    }
    @ModelAttribute
    void shared(Model model, HttpSession session) {
        var demo = state(session);
        synchronized (demo) {
            model.addAttribute("demo",demo);
            model.addAttribute("banks",BankingDemoState.BANKS);
            model.addAttribute("section","accounts");
        }
    }
    private BankAccount account(BankingDemoState demo, String id) {
        var account = demo.account(id);
        if (account == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Bank account not found in this demo session");
        return account;
    }
    private WithdrawalRequest request(BankingDemoState demo, String id) {
        var request = demo.request(id);
        if (request == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Withdrawal not found in this demo session");
        return request;
    }
    @GetMapping({"", "/accounts"})
    String accounts() { return "banking/accounts"; }

    @GetMapping("/accounts/new")
    String newAccount(Model model) {
        var form = new BankAccountForm(); form.setHolder("Alex Morgan");
        model.addAttribute("accountForm",form); model.addAttribute("editing",false);
        return "banking/account-form";
    }
    @GetMapping("/accounts/{id}")
    String details(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("account",account(demo,id)); model.addAttribute("locked",demo.hasPending(id)); }
        return "banking/account-details";
    }
    @GetMapping("/accounts/{id}/edit")
    String edit(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("accountForm",BankAccountForm.from(account(demo,id))); model.addAttribute("locked",demo.hasPending(id)); }
        model.addAttribute("editing",true); model.addAttribute("accountId",id);
        return "banking/account-form";
    }
    @PostMapping("/accounts/save")
    String saveAccount(@RequestParam(required=false) String id, @ModelAttribute("accountForm") BankAccountForm form,
                       org.springframework.validation.BindingResult binding, HttpSession session, Model model, RedirectAttributes flash) {
        var demo = state(session);
        synchronized (demo) {
            if (id != null) account(demo,id);
            validator.validate(form, binding);
            if (!binding.hasErrors()) {
                String error = demo.validateAccount(id, form);
                if (error != null) binding.reject("accountRule", error);
            }
            if (binding.hasErrors()) {
                model.addAttribute("error", "Please check the highlighted fields."); model.addAttribute("editing",id != null); model.addAttribute("accountId",id);
                model.addAttribute("locked",id != null && demo.hasPending(id));
                return "banking/account-form";
            }
            var saved = demo.saveAccount(id,form);
            flash.addFlashAttribute("notice",id == null ? "Bank account saved. Ownership has not been verified by the bank." : "Bank account updated.");
            return "redirect:/banking/accounts/" + saved.id();
        }
    }
    @GetMapping("/accounts/{id}/remove")
    String removePage(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("account",account(demo,id)); model.addAttribute("locked",demo.hasPending(id)); }
        return "banking/account-remove";
    }
    @PostMapping("/accounts/{id}/remove")
    String remove(@PathVariable String id, HttpSession session, RedirectAttributes flash) {
        var demo = state(session);
        synchronized (demo) {
            account(demo,id);
            if (!demo.removeAccount(id)) { flash.addFlashAttribute("error","Cancel the pending withdrawal before removing this bank account."); return "redirect:/banking/accounts/"+id+"/remove"; }
        }
        flash.addFlashAttribute("notice","Bank account removed. Existing withdrawal history is retained.");
        return "redirect:/banking/accounts";
    }
    @GetMapping("/withdrawals/new")
    String withdrawal(Model model, HttpSession session) {
        var demo = state(session);
        synchronized (demo) {
            var review = demo.getReview();
            model.addAttribute("selectedAccount",review == null ? "" : review.account().id());
            model.addAttribute("amount",review == null ? "" : review.amount().toPlainString());
        }
        model.addAttribute("section","withdraw");
        return "banking/withdrawal-form";
    }
    @PostMapping("/withdrawals/review")
    String prepareReview(@RequestParam(defaultValue="") String accountId, @RequestParam(defaultValue="") String amount,
                         HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) {
            model.addAttribute("section","withdraw");
            String error = demo.validateWithdrawal(accountId,amount);
            if (error != null) {
                model.addAttribute("error",error); model.addAttribute("selectedAccount",accountId); model.addAttribute("amount",amount);
                return "banking/withdrawal-form";
            }
            demo.prepareReview(accountId,amount);
        }
        return "redirect:/banking/withdrawals/review";
    }
    @GetMapping("/withdrawals/review")
    String review(HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) {
            if (demo.getReview() == null) return "redirect:/banking/withdrawals/new";
            model.addAttribute("review",demo.getReview());
        }
        model.addAttribute("section","withdraw");
        return "banking/withdrawal-review";
    }
    @PostMapping("/withdrawals/submit")
    String submit(@RequestParam(defaultValue="") String token, HttpSession session, RedirectAttributes flash) {
        var demo = state(session);
        synchronized (demo) {
            try { return "redirect:/banking/withdrawals/"+demo.submit(token).id()+"/success"; }
            catch (IllegalArgumentException error) { flash.addFlashAttribute("error",error.getMessage()); return "redirect:/banking/withdrawals/new"; }
        }
    }
    @GetMapping("/withdrawals")
    String history(@RequestParam(defaultValue="All") String status,
                   @RequestParam(defaultValue="") String accountId, Model model, HttpSession session) {
        if (!Set.of("All","Pending","Completed","Cancelled").contains(status)) status = "All";
        var demo = state(session);
        final String filter = status;
        synchronized (demo) { model.addAttribute("requests",demo.history(filter, accountId)); }
        model.addAttribute("statuses", new String[]{"All","Pending","Completed","Cancelled"});
        model.addAttribute("accountFilter",accountId);
        model.addAttribute("filter",filter); model.addAttribute("section","history");
        return "banking/withdrawal-history";
    }
    @GetMapping("/withdrawals/{id}")
    String requestDetails(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("request",request(demo,id)); }
        model.addAttribute("section","history");
        return "banking/withdrawal-details";
    }
    @GetMapping("/withdrawals/{id}/success")
    String success(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("request",request(demo,id)); }
        model.addAttribute("section","withdraw");
        return "banking/withdrawal-success";
    }
    @GetMapping("/withdrawals/{id}/cancel")
    String cancelPage(@PathVariable String id, HttpSession session, Model model) {
        var demo = state(session);
        synchronized (demo) { model.addAttribute("request",request(demo,id)); }
        model.addAttribute("section","history");
        return "banking/withdrawal-cancel";
    }
    @PostMapping("/withdrawals/{id}/cancel")
    String cancel(@PathVariable String id, HttpSession session, RedirectAttributes flash) {
        var demo = state(session);
        synchronized (demo) {
            request(demo,id);
            if (demo.cancel(id)) flash.addFlashAttribute("notice","Request cancelled. Reserved funds are available again.");
            else flash.addFlashAttribute("error","Only a pending request can be cancelled.");
        }
        return "redirect:/banking/withdrawals/"+id;
    }
    @PostMapping("/demo/reset")
    String reset(HttpSession session, RedirectAttributes flash) {
        var demo = state(session);
        synchronized (demo) { demo.resetSample(); }
        flash.addFlashAttribute("notice","Your Member 4 demo data has been reset.");
        return "redirect:/banking/accounts";
    }
}
