package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.FilingRecord;
import com.bpmnworkflow.repository.FilingRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("parseService")
@Slf4j
public class ParseService implements JavaDelegate {

    @Autowired
    private FilingRepository repo;

    @Override
    public void execute(DelegateExecution execution) {

        Long fileId = (Long) execution.getVariable("fileId");
        log.info("=== STEP 3: ParseService | fileId={}", fileId);

        FilingRecord record = repo.findById( fileId).get();

        // IDEMPOTENCY CHECK
        if (record.getParsedDone() != null && record.getParsedDone() == 1) {
            log.info("=== STEP 3: IDEMPOTENCY HIT — already parsed, skipping");
            return;
        }

        log.info("=== STEP 3: Parsing CSV rows...");

        record.setParsedDone(1);
        record.setStatus("PARSED");

        repo.save(record);
        log.info("=== STEP 3: Parse complete");

    }
}
