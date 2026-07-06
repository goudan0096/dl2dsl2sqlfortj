package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class SemanticModel {
    private String domainName;
    private List<TableDef> tables;

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }
    public List<TableDef> getTables() { return tables; }
    public void setTables(List<TableDef> tables) { this.tables = tables; }
}
