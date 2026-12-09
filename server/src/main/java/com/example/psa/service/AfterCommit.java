package com.example.psa.service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Runs work (sending an email) once the current transaction has committed, on a virtual thread,
 * so the request doesn't wait on the mail server and a rolled-back change never emails anyone.
 */
final class AfterCommit {
    private AfterCommit() {}

    static void run(Runnable work) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            Thread.ofVirtual().start(work);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                Thread.ofVirtual().start(work);
            }
        });
    }
}
