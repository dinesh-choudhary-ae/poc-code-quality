package com.bpmnworkflow.repository;

import com.bpmnworkflow.entity.WorkflowStepAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkflowStepAuditRepository extends JpaRepository<WorkflowStepAudit, Long> {

    // 🔥 KEY METHOD (used in AML & Duplicate service)
    boolean existsByProcessInstanceIdAndStepName(String processInstanceId, String stepName);

}
