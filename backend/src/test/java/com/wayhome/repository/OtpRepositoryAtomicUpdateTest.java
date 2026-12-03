package com.wayhome.repository;

import com.wayhome.model.OtpVerification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:otp-atomic-test;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OtpRepositoryAtomicUpdateTest {

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void concurrentFailedAttemptsCannotExceedLimit() throws Exception {
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TransactionTemplate transaction = newTransactionTemplate();
        Long otpId = transaction.execute(status -> otpRepository.saveAndFlush(newOtp()).getId());
        int successfulUpdates = runConcurrentUpdates(otpId, false, transaction);

        assertEquals(5, successfulUpdates);
        OtpVerification persisted = transaction.execute(
                status -> otpRepository.findById(otpId).orElseThrow());
        assertEquals(5, persisted.getAttempts());
    }

    @Test
    void concurrentSuccessfulVerificationsConsumeOtpOnlyOnce() throws Exception {
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TransactionTemplate transaction = newTransactionTemplate();
        Long otpId = transaction.execute(status -> otpRepository.saveAndFlush(newOtp()).getId());
        int successfulUpdates = runConcurrentUpdates(otpId, true, transaction);

        assertEquals(1, successfulUpdates);
        OtpVerification persisted = transaction.execute(
                status -> otpRepository.findById(otpId).orElseThrow());
        assertEquals(true, persisted.isUsed());
    }

    private int runConcurrentUpdates(Long otpId, boolean consume, TransactionTemplate transaction)
            throws Exception {
        int workers = 8;
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        Instant now = Instant.now();

        try {
            for (int i = 0; i < workers; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return transaction.execute(status -> consume
                            ? otpRepository.consumeIfAllowed(otpId, 5, now)
                            : otpRepository.incrementAttemptsIfAllowed(otpId, 5, now));
                }));
            }
            start.countDown();
            int successfulUpdates = 0;
            for (Future<Integer> result : results) {
                successfulUpdates += result.get();
            }
            return successfulUpdates;
        } finally {
            executor.shutdownNow();
        }
    }

    private TransactionTemplate newTransactionTemplate() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return transaction;
    }

    private OtpVerification newOtp() {
        Instant now = Instant.now();
        return OtpVerification.builder()
                .email("atomic@wayhome.test")
                .otpHash("test-hash")
                .createdAt(now)
                .expiresAt(now.plusSeconds(300))
                .attempts(0)
                .used(false)
                .purpose("PASSWORD_RESET")
                .build();
    }
}
