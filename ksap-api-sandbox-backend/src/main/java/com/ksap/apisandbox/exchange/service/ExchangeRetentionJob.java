package com.ksap.apisandbox.exchange.service;

import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExchangeRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRetentionJob.class);

    private final ExchangeRepository exchangeRepository;
    private final int retentionDays;
    private final int maxRows;

    public ExchangeRetentionJob(
            ExchangeRepository exchangeRepository,
            @Value("${api-sandbox.exchange.retention-days:14}") int retentionDays,
            @Value("${api-sandbox.exchange.max-rows:50000}") int maxRows) {
        this.exchangeRepository = exchangeRepository;
        this.retentionDays = retentionDays;
        this.maxRows = maxRows;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void purge() {
        Instant exchangeCutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        int deletedOld = exchangeRepository.deleteOlderThan(exchangeCutoff);
        int deletedOverflow = exchangeRepository.deleteBeyondMaxRows(maxRows);
        log.info("Retention purge done: exchangesOld={}, exchangesOverflow={}",
                deletedOld, deletedOverflow);
    }
}