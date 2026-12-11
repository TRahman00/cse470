package com.mfsfraudgraph.repository;

import com.mfsfraudgraph.model.InvestigationCase;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface InvestigationCaseRepository extends MongoRepository<InvestigationCase, String> {
}
