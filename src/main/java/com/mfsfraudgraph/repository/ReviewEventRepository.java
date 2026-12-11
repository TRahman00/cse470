package com.mfsfraudgraph.repository;

import com.mfsfraudgraph.model.ReviewEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReviewEventRepository extends MongoRepository<ReviewEvent, String> {

    List<ReviewEvent> findByCaseIdOrderByRecordedAtDesc(String caseId);
}
