package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.FilingRecord;
import com.bpmnworkflow.repository.FilingRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("fileUploadService")
@Slf4j
public class FileUploadService implements JavaDelegate {
    @Autowired
    private FilingRepository repo;

    @Override
    public void execute(DelegateExecution execution) {

        String fileName = (String) execution.getVariable("fileName");

        log.info("=== STEP 1: FileUpload | file={}", fileName);

        // ─────────────────────────────────────────────────────
        // IDEMPOTENCY CHECK
        // If crash happened after DB save but before setting fileId variable
        // → on retry: FilingRecord already exists → reuse its ID → don't create duplicate
        // ─────────────────────────────────────────────────────
        FilingRecord existing = repo.findByFileName(fileName);

        //For the POC, I used fileName-based idempotency to keep
        // implementation simple. However, in production
        // we should move to a business-key-based approach
        // with DB constraints to handle concurrency and uniqueness properly

        if (existing != null) {
            log.info("=== STEP 1: IDEMPOTENCY HIT — FilingRecord already exists, id={}", existing.getId());
            // Just re-set the process variable so next steps can read it
            execution.setVariable("fileId", existing.getId());
            return;
        }

        // First time running — create new FilingRecord
        FilingRecord record = new FilingRecord();
        record.setFileName(fileName);
        record.setStatus("UPLOADED");
        record.setReadDone(0);
        record.setParsedDone(0);
        record.setValidatedDone(0);

        repo.save(record);

        log.info("=== STEP 1: FilingRecord saved. DB id={}", record.getId());

        // ─────────────────────────────────────────────────────
        // SET PROCESS VARIABLE "fileId"
        // This is the KEY communication mechanism between steps.
        // Every downstream step reads this variable to load the FilingRecord.
        // Without this → all downstream services throw NullPointerException ❌
        // ─────────────────────────────────────────────────────
        execution.setVariable("fileId", record.getId());

        log.info("=== STEP 1: Set fileId={} in process variables", record.getId());
    }
}
