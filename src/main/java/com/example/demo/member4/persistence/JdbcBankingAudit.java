package com.example.demo.member4.persistence;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.stereotype.Repository;

/** Week 10 read-only JDBC comparison using the same DataSource as Week 11 JPA. */
@Repository
public class JdbcBankingAudit {
    private final DataSource dataSource;
    public JdbcBankingAudit(DataSource dataSource) { this.dataSource = dataSource; }
    public record RequestSummary(String reference, BigDecimal amount, String status) {}
    public List<RequestSummary> findByStatus(String status) throws SQLException {
        var rows = new ArrayList<RequestSummary>();
        String sql = "SELECT id, amount, status FROM withdrawal_requests WHERE status = ? ORDER BY submitted_at DESC, id DESC";
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
            statement.setString(1, status);
            try (var result = statement.executeQuery()) {
                while (result.next()) rows.add(new RequestSummary(result.getString("id"), result.getBigDecimal("amount"), result.getString("status")));
            }
        }
        return List.copyOf(rows);
    }
}
