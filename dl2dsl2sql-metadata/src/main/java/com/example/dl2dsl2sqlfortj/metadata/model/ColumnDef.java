package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class ColumnDef {
    private String semanticName;
    private String physicalName;
    private String type;
    private boolean primaryKey;
    private boolean nullable = true;
    private String description;
    private List<String> businessAliases;
    private List<String> enumValues;
    private ForeignKeyRef foreignKey;

    public static class ForeignKeyRef {
        private String table;
        private String column;
        public String getTable() { return table; }
        public void setTable(String table) { this.table = table; }
        public String getColumn() { return column; }
        public void setColumn(String column) { this.column = column; }
    }

    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getPhysicalName() { return physicalName; }
    public void setPhysicalName(String physicalName) { this.physicalName = physicalName; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isPrimaryKey() { return primaryKey; }
    public void setPrimaryKey(boolean primaryKey) { this.primaryKey = primaryKey; }
    public boolean isNullable() { return nullable; }
    public void setNullable(boolean nullable) { this.nullable = nullable; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<String> getEnumValues() { return enumValues; }
    public void setEnumValues(List<String> enumValues) { this.enumValues = enumValues; }
    public ForeignKeyRef getForeignKey() { return foreignKey; }
    public void setForeignKey(ForeignKeyRef foreignKey) { this.foreignKey = foreignKey; }
}
