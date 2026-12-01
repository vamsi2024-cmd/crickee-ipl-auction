package com.crickee.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class SchedulerConfig {

    /**
     * Dedicated ScheduledExecutorService powering low-latency per-tournament auction
     * countdown timers, automatic SOLD/UNSOLD resolution, and AI bot reaction delays.
     */
    @Bean(name = "auctionScheduledExecutor", destroyMethod = "shutdownNow")
    public ScheduledExecutorService auctionScheduledExecutor() {
        return Executors.newScheduledThreadPool(6, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("crickee-auction-timer-" + thread.getId());
            thread.setDaemon(true);
            return thread;
        });
    }
}
