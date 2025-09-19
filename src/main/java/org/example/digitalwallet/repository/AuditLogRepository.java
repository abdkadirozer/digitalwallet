package org.example.digitalwallet.repository;

import org.example.digitalwallet.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByWalletIdOrderByEventTimeDesc(Long walletId);

    List<AuditLog> findByCustomerIdOrderByEventTimeDesc(Long customerId);

    List<AuditLog> findByUsernameOrderByEventTimeDesc(String username);

    List<AuditLog> findByEventTypeOrderByEventTimeDesc(String eventType);

    @Query("SELECT al FROM AuditLog al WHERE al.eventTime BETWEEN :startTime AND :endTime ORDER BY al.eventTime DESC")
    List<AuditLog> findByEventTimeBetween(@Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime);

    @Query("SELECT al FROM AuditLog al WHERE al.walletId = :walletId AND al.eventTime BETWEEN :startTime AND :endTime ORDER BY al.eventTime DESC")
    List<AuditLog> findByWalletIdAndEventTimeBetween(@Param("walletId") Long walletId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime);

    Page<AuditLog> findByCustomerIdOrderByEventTimeDesc(Long customerId, Pageable pageable);

    @Query("SELECT COUNT(al) FROM AuditLog al WHERE al.eventTime > :since")
    long countEventsSince(@Param("since") LocalDateTime since);

    // New methods for TASK-34 compliance reporting and integrity verification
    List<AuditLog> findByCustomerIdAndEventTimeBetweenOrderByEventTimeAsc(
        Long customerId, LocalDateTime from, LocalDateTime to);

    List<AuditLog> findByWalletIdAndEventTimeBetweenOrderByEventTimeAsc(
        Long walletId, LocalDateTime from, LocalDateTime to);

    List<AuditLog> findByEventTypeInAndEventTimeBetweenOrderByEventTimeAsc(
        List<String> eventTypes, LocalDateTime from, LocalDateTime to);

    List<AuditLog> findByEventTypeAndEventTimeBetweenOrderByEventTimeAsc(
        String eventType, LocalDateTime from, LocalDateTime to);

    List<AuditLog> findByEventTimeBetweenOrderByEventTimeAsc(
        LocalDateTime from, LocalDateTime to);

    long countByEventTimeBetween(LocalDateTime from, LocalDateTime to);

    Optional<AuditLog> findTopByOrderByIdDesc();

    List<AuditLog> findAllByOrderByIdAsc();

}