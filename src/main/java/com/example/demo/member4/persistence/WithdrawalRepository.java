package com.example.demo.member4.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WithdrawalRepository extends JpaRepository<WithdrawalEntity, String> {
    boolean existsByLinkedAccount_IdAndStatus(String accountId, String status);

    @Query("SELECT r FROM WithdrawalEntity r WHERE (:status = 'All' OR r.status = :status) " +
           "AND (:accountId = '' OR r.accountId = :accountId) ORDER BY r.submittedAt DESC, r.id DESC")
    List<WithdrawalEntity> findHistory(@Param("status") String status, @Param("accountId") String accountId);
}
