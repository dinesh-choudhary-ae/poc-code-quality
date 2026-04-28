package com.bpmnworkflow.service;
import com.bpmnworkflow.entity.FilingRecord;

import com.bpmnworkflow.repository.FilingRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("readFileService")
@Slf4j
public class ReadFileService implements JavaDelegate {

    @Autowired
    private FilingRepository repo;

    @Override
    public void execute(DelegateExecution execution) {

        // HOW STEP GETS INPUT FROM PREVIOUS STEP:
        // Step 1 (FileUploadService) set "fileId" as process variable.
        // Flowable stores all process variables in ACT_RU_VARIABLE table.
        // Even if server crashes and restarts, this variable is still there.
        // So this step reads "fileId" reliably every time.

        Long fileId = (Long) execution.getVariable("fileId");
        log.info("=== STEP 2: ReadFile | fileId={}", fileId);


        FilingRecord record = repo.findById( fileId).get();

        if (record.getReadDone() != null && record.getReadDone() == 1) {
            log.info("=== STEP 2: IDEMPOTENCY HIT — already read, skipping");
            return;
        }

        log.info("=== STEP 2: Reading file content...");

        record.setReadDone(1);
        record.setStatus("READ_DONE");

        repo.save(record);
        log.info("=== STEP 2: Read complete");
    }
}
