package com.mfsfraudgraph.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.mfsfraudgraph.model.AlertGroup;

public interface AlertGroupRepository extends MongoRepository<AlertGroup, String> {

    Optional<AlertGroup> findBySupportingTransactionId(String supportingTransactionId);
}
