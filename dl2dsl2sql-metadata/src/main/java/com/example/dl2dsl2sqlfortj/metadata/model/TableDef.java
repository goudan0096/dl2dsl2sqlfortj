package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class TableDef {
    private String domain;
    private String semanticName;
    private String physicalTable;
    private String description;
    private List<String> businessAliases;
    private List<ColumnDef> columns;
    private List<RelationshipDef> relationships;
    private SecurityDef security;

    public static class RelationshipDef {
        private String name;
        private String type; // MANY_TO_ONE, ONE_TO_MANY, ONE_TO_ONE
        private String targetTable;
        private String joinColumn;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getTargetTable() { return targetTable; }
        public void setTargetTable(String targetTable) { this.targetTable = targetTable; }
        public String getJoinColumn() { return joinColumn; }
        public void setJoinColumn(String joinColumn) { this.joinColumn = joinColumn; }
    }

    public static class SecurityDef {
        private List<String> sensitiveColumns;
        private boolean forbidWrite;

        public List<String> getSensitiveColumns() { return sensitiveColumns; }
        public void setSensitiveColumns(List<String> sensitiveColumns) { this.sensitiveColumns = sensitiveColumns; }
        public boolean isForbidWrite() { return forbidWrite; }
        public void setForbidWrite(boolean forbidWrite) { this.forbidWrite = forbidWrite; }
    }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getPhysicalTable() { return physicalTable; }
    public void setPhysicalTable(String physicalTable) { this.physicalTable = physicalTable; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<ColumnDef> getColumns() { return columns; }
    public void setColumns(List<ColumnDef> columns) { this.columns = columns; }
    public List<RelationshipDef> getRelationships() { return relationships; }
    public void setRelationships(List<RelationshipDef> relationships) { this.relationships = relationships; }
    public SecurityDef getSecurity() { return security; }
    public void setSecurity(SecurityDef security) { this.security = security; }
}
