package com.example.psa.service;

import com.example.psa.security.RlsContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Nightly: deletes documents that have been in the Trash longer than TrashService.RETENTION. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TrashPurgeJob {
    private final TrashService trashService;

    // 2:30 AM office time; override with app.trash.purge-cron
    @Scheduled(cron = "${app.trash.purge-cron:0 30 2 * * *}", zone = "Asia/Manila")
    public void run() {
        try {
            int n = RlsContext.asSystem(trashService::purgeExpired);
            if (n > 0) log.info("Trash: deleted {} expired document(s) for good", n);
        } catch (RuntimeException e) {
            log.error("Trash purge failed; it will retry tomorrow", e);
        }
    }
}
