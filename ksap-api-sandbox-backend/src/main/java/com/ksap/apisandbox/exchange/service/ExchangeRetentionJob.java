package com.ksap.apisandbox.exchange.service;

import com.ksap.apisandbox.exchange.repository.ExchangeRepository;
import com.ksap.apisandbox.scenario.repository.ScenarioRunRepository;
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
    private final ScenarioRunRepository scenarioRunRepository;
    private final int retentionDays;
    private final int maxRows;
    private final int scenarioRetentionDays;

    public ExchangeRetentionJob(
            ExchangeRepository exchangeRepository,
            ScenarioRunRepository scenarioRunRepository,
            @Value("${api-sandbox.exchange.retention-days:14}") int retentionDays,
            @Value("${api-sandbox.exchange.max-rows:50000}") int maxRows,
            @Value("${api-sandbox.scenario.retention-days:90}") int scenarioRetentionDays) {
        this.exchangeRepository = exchangeRepository;
        this.scenarioRunRepository = scenarioRunRepository;
        this.retentionDays = retentionDays;
        this.maxRows = maxRows;
        this.scenarioRetentionDays = scenarioRetentionDays;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void purgeOnStartup() {
        purge();
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void purge() {
        Instant exchangeCutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        int deletedOld = exchangeRepository.deleteOlderThan(exchangeCutoff);
        int deletedOverflow = exchangeRepository.deleteBeyondMaxRows(maxRows);
        Instant runCutoff = Instant.now().minus(scenarioRetentionDays, ChronoUnit.DAYS);
        int deletedRuns = scenarioRunRepository.deleteOlderThan(runCutoff);
        log.info("Retention purge done: exchangesOld={}, exchangesOverflow={}, scenarioRunsOld={}",
                deletedOld, deletedOverflow, deletedRuns);
    }
}