package com.fintech.wallet.repository;

import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Integer> {

    List<Wallet> findByUserId(Integer userId);

    Optional<Wallet> findByUserIdAndCurrency(Integer userId, Currency currency);

    Optional<Wallet> findByCurrencyAndSystemWalletTrue(Currency currency);
}
