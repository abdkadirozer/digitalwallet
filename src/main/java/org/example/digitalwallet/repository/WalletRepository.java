package org.example.digitalwallet.repository;

import org.example.digitalwallet.entity.Wallet;
import org.example.digitalwallet.enums.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    List<Wallet> findByCustomerId(Long customerId);

    List<Wallet> findByCustomerIdAndCurrency(Long customerId, Currency currency);

    @Query("SELECT w FROM Wallet w WHERE w.customer.id = :customerId AND w.balance >= :minBalance")
    List<Wallet> findByCustomerIdAndBalanceGreaterThanEqual(@Param("customerId") Long customerId,
                                                           @Param("minBalance") BigDecimal minBalance);

    @Query("SELECT w FROM Wallet w WHERE w.customer.id = :customerId AND w.usableBalance >= :minUsableBalance")
    List<Wallet> findByCustomerIdAndUsableBalanceGreaterThanEqual(@Param("customerId") Long customerId,
                                                                 @Param("minUsableBalance") BigDecimal minUsableBalance);

    @Query("SELECT w FROM Wallet w WHERE w.customer.id = :customerId AND w.currency = :currency AND w.activeForShopping = true")
    List<Wallet> findActiveShoppingWalletsByCustomerAndCurrency(@Param("customerId") Long customerId,
                                                               @Param("currency") Currency currency);

    @Query("SELECT w FROM Wallet w WHERE w.customer.id = :customerId AND w.currency = :currency AND w.activeForWithdraw = true")
    List<Wallet> findActiveWithdrawWalletsByCustomerAndCurrency(@Param("customerId") Long customerId,
                                                               @Param("currency") Currency currency);

    Optional<Wallet> findByIdAndCustomerId(Long walletId, Long customerId);
}