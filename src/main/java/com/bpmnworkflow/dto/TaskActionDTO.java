package com.bpmnworkflow.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskActionDTO {

    private String taskId;
    private String decision;
    private String comments;
    private String decidedBy;
}
