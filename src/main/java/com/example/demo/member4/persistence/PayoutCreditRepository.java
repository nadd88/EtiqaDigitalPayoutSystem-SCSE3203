package com.example.demo.member4.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PayoutCreditRepository extends JpaRepository<PayoutCreditEntity, String> { boolean existsByPayoutId(String payoutId); }
