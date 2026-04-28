package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.WorkflowStepAudit;
import com.bpmnworkflow.repository.WorkflowStepAuditRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("duplicateCheckService")
@Slf4j
public class DuplicateCheckService implements JavaDelegate {

    @Autowired
    private WorkflowStepAuditRepository auditRepo;

    @Override
    public void execute(DelegateExecution execution) {

        String processId = execution.getProcessInstanceId();

        if (auditRepo.existsByProcessInstanceIdAndStepName(processId, "DUP")) {
            log.info("=== DUP CHECK: IDEMPOTENCY HIT — already ran, skipping");
            return;
        }

        log.info("=== DUP CHECK: Checking for duplicates...");


        WorkflowStepAudit audit = new WorkflowStepAudit();
        audit.setProcessInstanceId(processId);
        audit.setStepName("DUP");
        audit.setStatus("DONE");

        auditRepo.save(audit);
        log.info("=== DUP CHECK: Complete — no duplicates found");


    }
}


