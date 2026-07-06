package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;

import java.util.List;

public interface MetadataProvider {

    List<DomainInfo> listDomains();

    SemanticModel getModel(String domainName);

    List<TableSummary> getAllTableSummaries();

    TableDef getTableDef(String semanticTableName);

    List<JoinPath> getJoinPaths(String fromTable, String toTable);

    void refresh();
}
