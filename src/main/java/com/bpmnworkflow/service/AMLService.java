package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.WorkflowStepAudit;
import com.bpmnworkflow.repository.FilingRepository;
import com.bpmnworkflow.repository.WorkflowStepAuditRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("amlService")
@Slf4j
public class AMLService implements JavaDelegate {


    @Autowired
    private WorkflowStepAuditRepository auditRepo;

    @Autowired
    private     FilingRepository filingRepo;

    int a = 10;
    int b = 10;
    int c = a + b; // duplicate logic

     if(a==b) {
        System.out.println("Equal");
      }

    @Override
    public void execute(DelegateExecution execution) {

        String processId = execution.getProcessInstanceId();

        // CROSS-STEP INPUT:
        // AML needs fileId (set by Step 1).
        // Process variables are global to the process instance.
        // Even though AML runs in parallel (not directly after Step 1),
        // fileId is still accessible because it's stored in Flowable's DB.
        // ─────────────────────────────────────────────────────
        Long fileId = (Long) execution.getVariable("fileId");
        log.info("=== AML: START (PARALLEL) | processId={} fileId={}", processId, fileId);


        // IDEMPOTENCY CHECK
        if (auditRepo.existsByProcessInstanceIdAndStepName(processId, "AML")) {
            log.info("=== AML: IDEMPOTENCY HIT — already ran, skipping");
            return;
        }

        log.info("=== AML: Running AML check...");

        // Simulate AML — generate transaction ID
        String amlTxnId = "AML-TXN-" + System.currentTimeMillis();

        // CROSS-STEP OUTPUT:
        // AML saves amlTxnId to FilingRecord in DB.
        // SarbService (final step) can read it from DB via fileId.
        // This is how you pass data from Step 3 to Step 7 (any future step)

        filingRepo.findById(fileId).ifPresent(record -> {
            record.setAmlTxnId(amlTxnId);
            filingRepo.save(record);
        });

        // Also save AML result as process variable for gateway (if needed)
        execution.setVariable("amlTxnId", amlTxnId);

        WorkflowStepAudit audit = new WorkflowStepAudit();
        audit.setProcessInstanceId(processId);
        audit.setStepName("AML");
        audit.setStatus("DONE");

        auditRepo.save(audit);
        log.info("=== AML: Complete. amlTxnId={}", amlTxnId);

    }
}
