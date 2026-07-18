package com.edulinkgh.repositories;

import com.edulinkgh.models.Payment;
import com.edulinkgh.models.Session;
import com.edulinkgh.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByUserOrderByCreatedAtDesc(User user);

    void deleteByUser(User user);

    void deleteBySession(Session session);

    boolean existsByUserAndSessionAndTypeAndStatus(
        User user,
        Session session,
        Payment.PaymentType type,
        Payment.PaymentStatus status
    );

    @Query("SELECT COALESCE(SUM(p.amountGhc), 0.0) FROM Payment p WHERE p.user = :teacher " +
           "AND p.type = 'SESSION_FEE' AND p.status = 'COMPLETED'")
    Double getTotalEarningsByTeacher(User teacher);

    @Query("SELECT COALESCE(SUM(p.amountGhc), 0.0) FROM Payment p WHERE p.user = :teacher " +
           "AND p.type IN ('SESSION_FEE','PAYOUT') " +
           "AND p.status IN ('COMPLETED','PENDING')")
    Double getAvailableBalanceByTeacher(User teacher);

    @Query("SELECT COALESCE(SUM(-p.amountGhc), 0.0) FROM Payment p WHERE p.type = 'PLATFORM_FEE' " +
           "AND p.status = 'COMPLETED'")
    Double getTotalPlatformRevenue();

    @Query("SELECT COUNT(DISTINCT p.user) FROM Payment p WHERE p.type = 'SESSION_FEE' " +
           "AND p.status = 'COMPLETED'")
    Long countActiveStudents();
}
