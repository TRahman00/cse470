package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.ImportIssue;

import java.util.List;
import java.util.Map;

/** Checks one CSV row. Returns an empty list when the row is fine. */
public interface RowValidator {

    List<ImportIssue> validate(int rowNumber, Map<String, String> row);
}
