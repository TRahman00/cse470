package com.bracu.fraudgraph.repository;

import com.bracu.fraudgraph.domain.AlertRecord;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;

/** Read-only access to alerts. */
public interface AlertRecordRepository extends Repository<AlertRecord, String> {

    List<AlertRecord> findByIdIn(Collection<String> ids);
}
