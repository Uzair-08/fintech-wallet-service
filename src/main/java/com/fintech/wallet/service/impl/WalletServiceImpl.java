package com.fintech.wallet.service.impl;

import com.fintech.wallet.client.LedgerServiceClient;
import com.fintech.wallet.constants.WalletConstants;
import com.fintech.wallet.dto.CreateWalletRequest;
import com.fintech.wallet.dto.TransferRequest;
import com.fintech.wallet.enums.Currency;
import com.fintech.wallet.entity.Wallet;
import com.fintech.wallet.exception.ResourceNotFoundException;
import com.fintech.wallet.repository.WalletRepository;
import com.fintech.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final LedgerServiceClient ledgerServiceClient;
    private final MessageSource messageSource;

    @Override
    @Transactional
    public Wallet createWallet(Integer userId, CreateWalletRequest request) {
        log.debug("CREATE_WALLET | userId={} | currency={}", userId, request.getCurrency());

        if (userId.equals(WalletConstants.COMMISSION_USER_ID) || userId.equals(WalletConstants.SYSTEM_USER_ID)) {
            log.warn("CREATE_WALLET REJECTED | reason=SYSTEM_USER | userId={}", userId);
            throw new IllegalArgumentException(
                    messageSource.getMessage("error.wallet.system.creation.denied", null, Locale.getDefault()));
        }

        if (walletRepository.findByUserIdAndCurrency(userId, request.getCurrency()).isPresent()) {
            log.warn("CREATE_WALLET REJECTED | reason=DUPLICATE | userId={} | currency={}", userId, request.getCurrency());
            throw new IllegalArgumentException(
                    messageSource.getMessage("error.wallet.already.exists", new Object[]{request.getCurrency()}, Locale.getDefault()));
        }

        Wallet wallet = walletRepository.save(Wallet.builder()
                .userId(userId)
                .currency(request.getCurrency())
                .availableBalance(BigDecimal.ZERO)
                .systemWallet(false)
                .build());
        log.info("CREATE_WALLET OK | userId={} | currency={} | walletId={}", userId, request.getCurrency(), wallet.getId());
        return wallet;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Wallet> getUserWallets(Integer userId) {
        log.debug("LIST_WALLETS | userId={}", userId);
        return walletRepository.findByUserId(userId);
    }

    @Override
    public List<Wallet> getAllWallets() {
        return walletRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Wallet getWallet(Integer walletId) {
        return walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.wallet.not.found", new Object[]{walletId}, Locale.getDefault())));
    }

    @Override
    @Transactional
    public Wallet deposit(Integer userId, Integer walletId, BigDecimal amount) {
        log.info("DEPOSIT BEGIN | userId={} | walletId={} | amount={}", userId, walletId, amount);

        Wallet userWallet = getWallet(walletId);
        validateOwnership(userId, userWallet);
        validateActive(userWallet);

        Wallet systemWallet = findSystemWallet(userWallet.getCurrency());
        TransferRequest req = TransferRequest.builder()
                .fromWalletId(systemWallet.getId())
                .toWalletId(userWallet.getId())
                .amount(amount)
                .description(messageSource.getMessage("wallet.description.deposit", null, Locale.getDefault()))
                .build();
        var resp = ledgerServiceClient.transfer(req);
        log.info("DEPOSIT OK | userId={} | walletId={} | amount={} | refId={}", userId, walletId, amount, resp.getReferenceId());
        return walletRepository.findById(walletId).orElseThrow();
    }

    @Override
    @Transactional
    public Wallet withdraw(Integer userId, Integer walletId, BigDecimal amount) {
        log.info("WITHDRAW BEGIN | userId={} | walletId={} | amount={}", userId, walletId, amount);

        Wallet userWallet = getWallet(walletId);
        validateOwnership(userId, userWallet);
        validateActive(userWallet);

        Wallet systemWallet = findSystemWallet(userWallet.getCurrency());
        TransferRequest req = TransferRequest.builder()
                .fromWalletId(userWallet.getId())
                .toWalletId(systemWallet.getId())
                .amount(amount)
                .description(messageSource.getMessage("wallet.description.withdrawal", null, Locale.getDefault()))
                .build();
        var resp = ledgerServiceClient.transfer(req);
        log.info("WITHDRAW OK | userId={} | walletId={} | amount={} | refId={}", userId, walletId, amount, resp.getReferenceId());
        return walletRepository.findById(walletId).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Wallet findSystemWallet(Currency currency) {
        return walletRepository.findByUserIdAndCurrency(WalletConstants.SYSTEM_USER_ID, currency)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.system.wallet.not.found", new Object[]{currency}, Locale.getDefault())));
    }

    @Override
    @Transactional
    public Wallet getOrCreateWallet(Integer userId, Currency currency) {
        return walletRepository.findByUserIdAndCurrency(userId, currency)
                .orElseGet(() -> {
                    log.info("AUTO_CREATE_WALLET | userId={} | currency={}", userId, currency);
                    return walletRepository.save(Wallet.builder()
                            .userId(userId).currency(currency)
                            .availableBalance(BigDecimal.ZERO)
                            .systemWallet(false)
                            .active(true).build());
                });
    }

    @Override
    @Transactional
    public Wallet toggleFreeze(Integer walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        messageSource.getMessage("error.wallet.not.found.by.id", new Object[]{walletId}, Locale.getDefault())));
        boolean newState = !Boolean.TRUE.equals(wallet.getActive());
        wallet.setActive(newState);
        Wallet saved = walletRepository.save(wallet);
        log.info("TOGGLE_FREEZE | walletId={} | active={}", walletId, newState);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Currency, BigDecimal> getLiquidityMetrics() {
        return walletRepository.findAll().stream()
                .filter(w -> !Boolean.TRUE.equals(w.getSystemWallet()))
                .collect(Collectors.groupingBy(
                        Wallet::getCurrency,
                        Collectors.reducing(BigDecimal.ZERO, Wallet::getAvailableBalance, BigDecimal::add)
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Currency, BigDecimal> getRevenueMetrics() {
        return walletRepository.findAll().stream()
                .filter(w -> WalletConstants.COMMISSION_USER_ID == w.getUserId())
                .collect(Collectors.groupingBy(
                        Wallet::getCurrency,
                        Collectors.reducing(BigDecimal.ZERO, Wallet::getAvailableBalance, BigDecimal::add)
                ));
    }

    private void validateOwnership(Integer userId, Wallet wallet) {
        if (!wallet.getUserId().equals(userId)) {
            log.warn("OWNERSHIP CHECK FAILED | userId={} | walletId={} | walletOwner={}",
                    userId, wallet.getId(), wallet.getUserId());
            throw new IllegalArgumentException(
                    messageSource.getMessage("error.wallet.ownership", null, Locale.getDefault()));
        }
    }

    private void validateActive(Wallet wallet) {
        if (!Boolean.TRUE.equals(wallet.getActive())) {
            log.warn("WALLET INACTIVE | walletId={}", wallet.getId());
            throw new IllegalArgumentException(
                    messageSource.getMessage("error.wallet.frozen", null, Locale.getDefault()));
        }
    }
}
