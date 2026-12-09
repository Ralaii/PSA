package com.example.psa.service;

import com.example.psa.security.RlsContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Nightly: deletes login sessions that expired more than a day ago, so the sessions table stays small. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionPurgeJob {
    private final SessionService sessionService;

    // 3:00 AM office time; override with app.session.purge-cron
    @Scheduled(cron = "${app.session.purge-cron:0 0 3 * * *}", zone = "Asia/Manila")
    public void run() {
        try {
            int n = RlsContext.asSystem(sessionService::purgeExpiredSessions);
            if (n > 0) log.info("Sessions: deleted {} expired session(s)", n);
        } catch (RuntimeException e) {
            log.error("Session purge failed; it will retry tomorrow", e);
        }
    }
}
