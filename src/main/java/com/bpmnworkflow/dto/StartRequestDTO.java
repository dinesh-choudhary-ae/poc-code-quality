package com.bpmnworkflow.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StartRequestDTO {
    private String fileName;
    private String bankCode;
    private String uploadedBy;
    private Integer fileSizeKb;
    private String filePath;

    }
