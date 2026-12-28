package com.example.demo;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/demo")
public class DemoIntegrationController {
    private final DemoIntegration integration;
    public DemoIntegrationController(DemoIntegration integration) { this.integration = integration; }
    public record CreditRequest(String reference, String payoutId, String customerId, BigDecimal amount) {}
    @PostMapping("/payout-credit")
    @PreAuthorize("hasRole('STAFF')")
    ResponseEntity<?> credit(@RequestBody CreditRequest request) {
        try { return ResponseEntity.ok(integration.credit(request.reference(), request.payoutId(), request.customerId(), request.amount())); }
        catch(IllegalArgumentException ex) { return ResponseEntity.badRequest().body(Map.of("message",ex.getMessage())); }
        catch(org.springframework.dao.DataAccessException | org.springframework.transaction.TransactionException ex) {
            return ResponseEntity.status(503).body(Map.of("message", "The credit could not be confirmed. Check payout history before retrying."));
        }
    }
}
