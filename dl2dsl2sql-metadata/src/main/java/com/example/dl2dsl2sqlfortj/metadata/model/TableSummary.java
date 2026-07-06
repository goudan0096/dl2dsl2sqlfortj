package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class TableSummary {
    private String semanticName;
    private String description;
    private List<String> businessAliases;
    private List<String> columnNames;

    public TableSummary() {}
    public TableSummary(String semanticName, String description, List<String> businessAliases, List<String> columnNames) {
        this.semanticName = semanticName;
        this.description = description;
        this.businessAliases = businessAliases;
        this.columnNames = columnNames;
    }

    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<String> getColumnNames() { return columnNames; }
    public void setColumnNames(List<String> columnNames) { this.columnNames = columnNames; }
}
