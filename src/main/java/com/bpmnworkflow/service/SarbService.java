package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.FilingRecord;
import com.bpmnworkflow.entity.WorkflowStepAudit;
import com.bpmnworkflow.repository.FilingRepository;
import com.bpmnworkflow.repository.WorkflowStepAuditRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * FINAL STEP: SARB Submission
 *
 * CROSS-STEP DATA ACCESS:
 * This step reads data from multiple previous steps:
 *   - fileId (set by Step 1 — FileUploadService)
 *   - amlTxnId (set in FilingRecord by AMLService)
 *   - decision (set by human task completion in controller)
 *
 * All this data is available because:
 *   - Process variables (fileId, decision) stored in Flowable DB (ACT_RU_VARIABLE)
 *   - Business data (amlTxnId) stored in our FilingRecord table
 *
 * IDEMPOTENCY:
 * Without idempotency: crash after SARB ref generated but before saved → retry generates DIFFERENT ref ❌
 * With idempotency: crash recovery returns SAME ref ✅
 */

@Component("sarbService")
@Slf4j
public class SarbService implements JavaDelegate {

    @Autowired
    private FilingRepository repo;

    @Autowired
    private WorkflowStepAuditRepository auditRepo;

    @Override
    public void execute(DelegateExecution execution) {

        String processId = execution.getProcessInstanceId();

        Long fileId = (Long) execution.getVariable("fileId");

        log.info("=== STEP 7: SarbService | processId={} fileId={}", processId, fileId);


        FilingRecord record = repo.findById( fileId).get();

        // IDEMPOTENCY CHECK — CRITICAL here
        // If crash happens after generating SARB ref but before process ends,
        // Flowable will retry this service task.
        // Without check → new SARB ref generated → DUPLICATE
        // With check → existing SARB ref restored as process variable
        if (record.getSarbReference() != null) {
            log.info("=== STEP 7: IDEMPOTENCY HIT — SARB ref already exists: {}", record.getSarbReference());
            execution.setVariable("sarbReference", record.getSarbReference());
            return;
        }

        // CROSS-STEP DATA ACCESS:
        // Read amlTxnId that was saved to DB by AMLService (parallel step)
        // This is how Step 7 gets data from Step 3 (AML)
        String amlTxnId = record.getAmlTxnId();
        log.info("=== STEP 7: Using AML txn from Step 3: {}", amlTxnId);

        String ref = "SARB-" + System.currentTimeMillis();
        log.info("=== STEP 7: Generated SARB Reference: {}", ref);


        record.setSarbReference(ref);
        record.setStatus("COMPLETED");

        repo.save(record);

        // Mark as done in audit
        WorkflowStepAudit audit = new WorkflowStepAudit ();
        audit.setProcessInstanceId(processId);
        audit.setStepName("SARB_SUBMISSION");
        audit.setStatus("DONE");
        auditRepo.save(audit);

        execution.setVariable("sarbReference", ref);
        log.info("=== STEP 7: SARB Submission COMPLETE. ref={}", ref);

    }
}
