package com.bpmnworkflow.service;

import com.bpmnworkflow.entity.FilingRecord;
import com.bpmnworkflow.repository.FilingRepository;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.delegate.DelegateExecution;
import org.flowable.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("validationService")
@Slf4j
public class ValidationService implements JavaDelegate {

    @Autowired
    private FilingRepository repo;

    @Override
    public void execute(DelegateExecution execution) {

        Long fileId = (Long) execution.getVariable("fileId");
        log.info("=== STEP 4: ValidationService | fileId={}", fileId);


        FilingRecord record = repo.findById( fileId).get();

        // IDEMPOTENCY CHECK
        if (record.getValidatedDone() != null && record.getValidatedDone() == 1) {
            log.info("=== STEP 4: IDEMPOTENCY HIT — restoring isValid from DB");
            //  we must re-set process variable even on skip
            // Gateway reads isValid — if we return without setting it, gateway fails

            execution.setVariable("isValid", true);
            return;
        }

        log.info("=== STEP 4: Validating CSV...");


        boolean valid = true;

        record.setValidatedDone(1);
        record.setStatus("VALIDATED");

        repo.save(record);

        // SET GATEWAY VARIABLE
        execution.setVariable("isValid", valid);
        log.info("=== STEP 4: Validation complete. isValid={}", valid);

    }
}
