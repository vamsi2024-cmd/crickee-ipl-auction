package com.crickee.auction;

import com.crickee.dto.AuctionDtos.AuctionEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ScheduledExecutorService-driven countdown timer manager for live auctions.
 * Maintains one active timer per tournament, broadcasts 1-second STOMP ticks,
 * and invokes automatic resolution callbacks when the countdown reaches zero.
 */
@Component
public class AuctionTimerManager {

    private static final Logger log = LoggerFactory.getLogger(AuctionTimerManager.class);

    private final ScheduledExecutorService scheduler;
    private final SimpMessagingTemplate messagingTemplate;
    private final Map<Long, ActiveTimer> activeTimers = new ConcurrentHashMap<>();

    public AuctionTimerManager(
            @Qualifier("auctionScheduledExecutor") ScheduledExecutorService scheduler,
            SimpMessagingTemplate messagingTemplate) {
        this.scheduler = scheduler;
        this.messagingTemplate = messagingTemplate;
    }

    public record TimerSnapshot(int remainingSeconds, int totalSeconds, String phase) {}

    private static final class ActiveTimer {
        final AtomicInteger remainingSeconds;
        final int totalSeconds;
        final String phase;
        volatile ScheduledFuture<?> future;

        ActiveTimer(int seconds, String phase) {
            this.remainingSeconds = new AtomicInteger(seconds);
            this.totalSeconds = seconds;
            this.phase = phase;
        }
    }

    public void startOrResetTimer(Long tournamentId, int durationSeconds, String phase, Runnable onExpire) {
        cancelTimer(tournamentId);

        ActiveTimer timer = new ActiveTimer(durationSeconds, phase);
        activeTimers.put(tournamentId, timer);

        broadcastTick(tournamentId, durationSeconds, durationSeconds, phase);

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            try {
                int remaining = timer.remainingSeconds.decrementAndGet();
                if (remaining > 0) {
                    broadcastTick(tournamentId, remaining, timer.totalSeconds, timer.phase);
                } else {
                    broadcastTick(tournamentId, 0, timer.totalSeconds, timer.phase);
                    cancelTimer(tournamentId);
                    onExpire.run();
                }
            } catch (Exception ex) {
                log.error("Error inside auction timer tick for tournament {}", tournamentId, ex);
            }
        }, 1, 1, TimeUnit.SECONDS);

        timer.future = future;
    }

    public void scheduleDelayedTask(long delayMs, Runnable task) {
        scheduler.schedule(() -> {
            try {
                task.run();
            } catch (Exception ex) {
                log.error("Error inside delayed auction task", ex);
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    public void cancelTimer(Long tournamentId) {
        ActiveTimer existing = activeTimers.remove(tournamentId);
        if (existing != null && existing.future != null) {
            existing.future.cancel(false);
        }
    }

    public TimerSnapshot getSnapshot(Long tournamentId) {
        ActiveTimer timer = activeTimers.get(tournamentId);
        if (timer == null) {
            return new TimerSnapshot(0, 0, "IDLE");
        }
        return new TimerSnapshot(Math.max(0, timer.remainingSeconds.get()), timer.totalSeconds, timer.phase);
    }

    private void broadcastTick(Long tournamentId, int remaining, int total, String phase) {
        AuctionEventMessage event = new AuctionEventMessage(
                "TIMER_TICK",
                tournamentId,
                null,
                remaining,
                total,
                phase,
                null,
                null,
                null,
                Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/auction/" + tournamentId, event);
    }
}
