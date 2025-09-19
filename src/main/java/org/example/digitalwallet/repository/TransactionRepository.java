package org.example.digitalwallet.repository;

import org.example.digitalwallet.entity.Transaction;
import org.example.digitalwallet.enums.TransactionStatus;
import org.example.digitalwallet.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByWalletId(Long walletId);

    Page<Transaction> findByWalletId(Long walletId, Pageable pageable);

    List<Transaction> findByWalletIdAndStatus(Long walletId, TransactionStatus status);

    List<Transaction> findByWalletIdAndType(Long walletId, TransactionType type);

    @Query("SELECT t FROM Transaction t WHERE t.wallet.id = :walletId AND t.type = :type AND t.status = :status")
    List<Transaction> findByWalletIdAndTypeAndStatus(@Param("walletId") Long walletId,
                                                    @Param("type") TransactionType type,
                                                    @Param("status") TransactionStatus status);

    @Query("SELECT t FROM Transaction t WHERE t.wallet.customer.id = :customerId")
    List<Transaction> findByCustomerId(@Param("customerId") Long customerId);

    @Query("SELECT t FROM Transaction t WHERE t.wallet.customer.id = :customerId AND t.status = :status")
    List<Transaction> findByCustomerIdAndStatus(@Param("customerId") Long customerId,
                                               @Param("status") TransactionStatus status);

    @Query("SELECT t FROM Transaction t WHERE t.status = :status")
    List<Transaction> findByStatus(@Param("status") TransactionStatus status);

    @Query("SELECT t FROM Transaction t WHERE t.createdAt BETWEEN :startDate AND :endDate")
    List<Transaction> findByCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    @Query("SELECT t FROM Transaction t WHERE t.wallet.id = :walletId AND t.createdAt BETWEEN :startDate AND :endDate")
    List<Transaction> findByWalletIdAndCreatedAtBetween(@Param("walletId") Long walletId,
                                                       @Param("startDate") LocalDateTime startDate,
                                                       @Param("endDate") LocalDateTime endDate);
}