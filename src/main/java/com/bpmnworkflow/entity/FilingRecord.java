package com.bpmnworkflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.autoconfigure.domain.EntityScan;

@Entity
@Table(name = "FILING_RECORD")
@Getter
@Setter
public class FilingRecord {
    @Id
    @SequenceGenerator(name="seq", sequenceName="FILING_SEQ", allocationSize=1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator="seq")
    private Long id;

    @Column(name = "FILE_NAME")
    private String fileName;

    @Column(name = "STATUS")
    private String status;

    @Column(name = "SARB_REFERENCE")
    private String sarbReference;

    @Column(name = "READ_DONE")
    private Integer readDone;

    @Column(name = "PARSED_DONE")
    private Integer parsedDone;

    @Column(name = "VALIDATED_DONE")
    private Integer validatedDone;

    @Column(name = "AML_TXN_ID")
    private String amlTxnId;
}
