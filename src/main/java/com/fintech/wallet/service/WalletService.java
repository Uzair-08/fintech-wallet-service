package com.fintech.wallet.service;

import com.fintech.wallet.dto.CreateWalletRequest;
import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.entity.Wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface WalletService {

    Wallet createWallet(Integer userId, CreateWalletRequest request);

    List<Wallet> getUserWallets(Integer userId);

    List<Wallet> getAllWallets();

    Wallet getWallet(Integer walletId);

    Wallet deposit(Integer userId, Integer walletId, BigDecimal amount);

    Wallet withdraw(Integer userId, Integer walletId, BigDecimal amount);

    Wallet findSystemWallet(Currency currency);

    Wallet getOrCreateWallet(Integer userId, Currency currency);

    /**
     * Toggle the frozen/active state of a wallet. Returns the updated wallet.
     */
    Wallet toggleFreeze(Integer walletId);

    /**
     * Returns total available balance grouped by currency for all non-system wallets.
     */
    Map<Currency, BigDecimal> getLiquidityMetrics();

    /**
     * Returns total available balance grouped by currency for commission wallets only.
     */
    Map<Currency, BigDecimal> getRevenueMetrics();
}

