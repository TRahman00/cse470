
package com.mfsfraudgraph.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.mfsfraudgraph.model.DetectionRule;

public interface DetectionRuleRepository
        extends MongoRepository<DetectionRule, String> {

    List<DetectionRule> findAllByOrderByNameAsc();

    List<DetectionRule> findByEnabled(boolean enabled);
}
