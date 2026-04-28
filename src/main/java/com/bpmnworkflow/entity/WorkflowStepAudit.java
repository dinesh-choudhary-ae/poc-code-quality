package com.bpmnworkflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "WORKFLOW_STEP_AUDIT")
@Getter
@Setter
public class WorkflowStepAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_seq")
    @SequenceGenerator(
            name = "audit_seq",
            sequenceName = "WORKFLOW_STEP_AUDIT_SEQ",
            allocationSize = 1
    )    private Long id;

    @Column(name = "PROCESS_INSTANCE_ID")
    private String processInstanceId;

    @Column(name = "STEP_NAME")
    private String stepName;

    @Column(name = "STATUS")
    private String status;
}
