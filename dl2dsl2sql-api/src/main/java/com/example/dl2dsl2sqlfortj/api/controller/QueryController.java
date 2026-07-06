package com.example.dl2dsl2sqlfortj.api.controller;

import com.example.dl2dsl2sqlfortj.api.dto.QueryRequest;
import com.example.dl2dsl2sqlfortj.api.dto.QueryResponse;
import com.example.dl2dsl2sqlfortj.orchestration.QueryOrchestrator;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class QueryController {

    private final QueryOrchestrator orchestrator;

    public QueryController(QueryOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/query")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        String dbType = request.getDatabaseType() != null ? request.getDatabaseType() : "MYSQL";
        return orchestrator.execute(request.getQuery(), request.getDomain(), dbType);
    }
}
