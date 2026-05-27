package com.fintech.wallet.service;

import com.fintech.wallet.dto.CreateWalletRequest;
import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.entity.Wallet;

import java.math.BigDecimal;
import java.util.List;

public interface WalletService {

    Wallet createWallet(Integer userId, CreateWalletRequest request);

    List<Wallet> getUserWallets(Integer userId);

    Wallet getWallet(Integer walletId);

    Wallet deposit(Integer userId, Integer walletId, BigDecimal amount);

    Wallet withdraw(Integer userId, Integer walletId, BigDecimal amount);

    Wallet findSystemWallet(Currency currency);

    Wallet getOrCreateWallet(Integer userId, Currency currency);
}
