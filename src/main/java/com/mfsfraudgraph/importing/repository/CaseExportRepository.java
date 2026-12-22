package com.mfsfraudgraph.importing.repository;

import com.mfsfraudgraph.importing.domain.CaseExport;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CaseExportRepository extends MongoRepository<CaseExport, String> {

    List<CaseExport> findAllByOrderByGeneratedAtDesc();
}
