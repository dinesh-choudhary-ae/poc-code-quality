package com.bpmnworkflow.repository;

import com.bpmnworkflow.entity.FilingRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FilingRepository extends JpaRepository<FilingRecord, Long> {

    // Optional: find by status (useful for dashboards / queries)
    FilingRecord findByFileName(String fileName);
}
