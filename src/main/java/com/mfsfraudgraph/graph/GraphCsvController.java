package com.mfsfraudgraph.graph;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class GraphCsvController {
    private final GraphCsvService service;

    public GraphCsvController(GraphCsvService service) { this.service = service; }

    @GetMapping("/api/graph/latest")
    public GraphCsvService.GraphData latestGraph() {
        try {
            return service.latest();
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }
}