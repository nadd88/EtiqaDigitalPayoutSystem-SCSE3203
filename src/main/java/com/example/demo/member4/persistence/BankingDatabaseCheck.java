package com.example.demo.member4.persistence;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Optional local teaching diagnostic; it does not modify database records. */
@Component
@ConditionalOnProperty(name="etiqa.banking.verify-database", havingValue="true")
public class BankingDatabaseCheck implements CommandLineRunner {
    private final JdbcBankingAudit audit;
    public BankingDatabaseCheck(JdbcBankingAudit audit) { this.audit = audit; }
    public void run(String... args) throws Exception {
        var pending = audit.findByStatus("Pending");
        System.out.println("Banking JDBC check: " + pending.size() + " pending request(s). PreparedStatement read completed.");
    }
}
