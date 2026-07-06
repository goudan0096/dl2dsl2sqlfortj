package com.example.dl2dsl2sqlfortj.api.controller;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/metadata")
public class MetadataController {

    private final MetadataProvider metadataProvider;

    public MetadataController(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    @GetMapping("/tables")
    public List<TableSummary> getTables() {
        return metadataProvider.getAllTableSummaries();
    }

    @GetMapping("/domains")
    public List<DomainInfo> getDomains() {
        return metadataProvider.listDomains();
    }

    @GetMapping("/tables/{tableName}")
    public TableDef getTable(@PathVariable String tableName) {
        return metadataProvider.getTableDef(tableName);
    }
}
