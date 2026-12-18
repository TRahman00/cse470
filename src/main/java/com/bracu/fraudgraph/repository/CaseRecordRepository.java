package com.bracu.fraudgraph.repository;

import com.bracu.fraudgraph.domain.CaseRecord;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/** Read-only: it extends Repository (not MongoRepository), so it has no save or delete. */
public interface CaseRecordRepository extends Repository<CaseRecord, String> {

    Optional<CaseRecord> findById(String id);

    List<CaseRecord> findAllByOrderByCreatedAtDesc();
}
