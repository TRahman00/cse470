package com.mfsfraudgraph.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.mfsfraudgraph.model.Alert;

public interface AlertRepository extends MongoRepository<Alert, String> {

    List<Alert> findBySupportingTransactionId(String supportingTransactionId);
}
