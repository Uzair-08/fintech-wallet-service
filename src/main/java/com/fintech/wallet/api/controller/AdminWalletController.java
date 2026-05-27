package com.fintech.wallet.api.controller;

import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.exception.ResourceNotFoundException;
import com.fintech.wallet.repository.WalletRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/wallets/admin")
@RequiredArgsConstructor
@Tag(name = "Admin Wallet", description = "Admin specific wallet operations")
public class AdminWalletController {

    private final WalletRepository walletRepository;
    private final MessageSource messageSource;

    @PostMapping("/{walletId}/toggle-freeze")
    @Operation(summary = "Freeze or unfreeze a wallet")
    public ResponseEntity<Map<String, String>> toggleFreeze(@PathVariable Integer walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.wallet.not.found.by.id", new Object[]{walletId}, Locale.getDefault())));

        boolean newState = !Boolean.TRUE.equals(wallet.getActive());
        wallet.setActive(newState);
        walletRepository.save(wallet);

        String stateStr = newState ? "UNFROZEN" : "FROZEN";
        return ResponseEntity.ok(Map.of(
                "message", messageSource.getMessage("success.wallet.toggle.freeze", new Object[]{walletId, stateStr}, Locale.getDefault()),
                "status", "SUCCESS",
                "active", String.valueOf(newState)
        ));
    }

    @GetMapping("/metrics/liquidity")
    @Operation(summary = "Get total system liquidity by currency")
    public ResponseEntity<Map<Currency, BigDecimal>> getLiquidityMetrics() {
        List<Wallet> allWallets = walletRepository.findAll();
        Map<Currency, BigDecimal> liquidity = allWallets.stream()
                .filter(w -> !w.getSystemWallet())
                .collect(Collectors.groupingBy(
                        Wallet::getCurrency,
                        Collectors.reducing(BigDecimal.ZERO, Wallet::getAvailableBalance, BigDecimal::add)
                ));
        return ResponseEntity.ok(liquidity);
    }

    @GetMapping("/metrics/revenue")
    @Operation(summary = "Get total platform commission revenue by currency")
    public ResponseEntity<Map<Currency, BigDecimal>> getRevenueMetrics() {
        List<Wallet> allWallets = walletRepository.findAll();
        Map<Currency, BigDecimal> revenue = allWallets.stream()
                .filter(w -> w.getUserId() == com.fintech.wallet.constants.WalletConstants.COMMISSION_USER_ID)
                .collect(Collectors.groupingBy(
                        Wallet::getCurrency,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Wallet::getAvailableBalance,
                                BigDecimal::add)
                ));
        return ResponseEntity.ok(revenue);
    }
}
