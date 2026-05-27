package com.fintech.wallet.config;

import com.fintech.wallet.constants.WalletConstants;
import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final WalletRepository walletRepository;

    @Override
    @Transactional
    public void run(String... args) {
        BigDecimal balance = WalletConstants.SYSTEM_INITIAL_BALANCE;
        for (Currency c : Currency.values()) {
            if (walletRepository.findByUserIdAndCurrency(WalletConstants.SYSTEM_USER_ID, c).isEmpty()) {
                walletRepository.save(Wallet.builder()
                        .userId(WalletConstants.SYSTEM_USER_ID)
                        .currency(c)
                        .availableBalance(balance)
                        .systemWallet(true)
                        .build());
                log.info("INIT | Created SYSTEM wallet | currency={} | balance={}", c, balance);
            }
            if (walletRepository.findByUserIdAndCurrency(WalletConstants.COMMISSION_USER_ID, c).isEmpty()) {
                walletRepository.save(Wallet.builder()
                        .userId(WalletConstants.COMMISSION_USER_ID)
                        .currency(c)
                        .availableBalance(BigDecimal.ZERO)
                        .systemWallet(true)
                        .build());
                log.info("INIT | Created COMMISSION wallet | currency={} | balance=0", c);
            }
        }
        log.info("=== Wallet Service initialization complete ===");
    }
}
