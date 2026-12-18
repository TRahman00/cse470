package com.bracu.fraudgraph.repository;

import com.bracu.fraudgraph.domain.ReviewRecord;
import org.springframework.data.repository.Repository;

import java.util.List;

/** Read-only access to the decision history of a case. */
public interface ReviewRecordRepository extends Repository<ReviewRecord, String> {

    List<ReviewRecord> findByCaseIdOrderByRecordedAtAsc(String caseId);
}
