package com.busgo.wallet.service;

import com.busgo.common.exception.ResourceNotFoundException;
import com.busgo.common.util.CurrencyUtil;
import com.busgo.wallet.domain.TransactionType;
import com.busgo.wallet.domain.Wallet;
import com.busgo.wallet.domain.WalletTransaction;
import com.busgo.wallet.repository.WalletRepository;
import com.busgo.wallet.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository     walletRepo;
    private final WalletTransactionRepository txRepo;

    @Transactional
    public Wallet createWallet(UUID userId) {
        return walletRepo.findByUserId(userId).orElseGet(() ->
            walletRepo.save(Wallet.builder().userId(userId).balance(0L).build()));
    }

    /**
     * Credits a refund to user wallet.
     * Uses SELECT FOR UPDATE to prevent concurrent balance corruption.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletTransaction creditRefund(UUID userId, Long amountKobo, String description) {
        Wallet wallet = walletRepo.findByUserIdWithLock(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        long balanceBefore = wallet.getBalance();
        long balanceAfter  = balanceBefore + amountKobo;
        wallet.setBalance(balanceAfter);
        walletRepo.save(wallet);

        String reference = "REF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        WalletTransaction tx = WalletTransaction.builder()
            .walletId(wallet.getId())
            .userId(userId)
            .amount(amountKobo)
            .type(TransactionType.REFUND)
            .reference(reference)
            .description(description)
            .balanceBefore(balanceBefore)
            .balanceAfter(balanceAfter)
            .build();

        log.info("Wallet credited: userId={}, amount={}kobo, newBalance={}",
                 userId, amountKobo, balanceAfter);
        return txRepo.save(tx);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public WalletTransaction debit(UUID userId, Long amountKobo, String description) {
        Wallet wallet = walletRepo.findByUserIdWithLock(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        if (wallet.getBalance() < amountKobo)
            throw new RuntimeException(
                "Insufficient wallet balance. Available: ₦"
                + CurrencyUtil.koboToNaira(wallet.getBalance()));

        long balanceBefore = wallet.getBalance();
        wallet.setBalance(balanceBefore - amountKobo);
        walletRepo.save(wallet);

        String reference = "DEB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return txRepo.save(WalletTransaction.builder()
            .walletId(wallet.getId()).userId(userId).amount(amountKobo)
            .type(TransactionType.DEBIT).reference(reference).description(description)
            .balanceBefore(balanceBefore).balanceAfter(wallet.getBalance()).build());
    }
}
