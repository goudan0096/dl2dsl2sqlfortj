package com.example.dl2dsl2sqlfortj.metadata.model;

public class JoinPath {
    private String fromTable;
    private String toTable;
    private String fromColumn;
    private String toColumn;
    private String joinType; // MANY_TO_ONE, ONE_TO_MANY, ONE_TO_ONE

    public JoinPath() {}
    public JoinPath(String fromTable, String toTable, String fromColumn, String toColumn, String joinType) {
        this.fromTable = fromTable;
        this.toTable = toTable;
        this.fromColumn = fromColumn;
        this.toColumn = toColumn;
        this.joinType = joinType;
    }

    public String getFromTable() { return fromTable; }
    public void setFromTable(String fromTable) { this.fromTable = fromTable; }
    public String getToTable() { return toTable; }
    public void setToTable(String toTable) { this.toTable = toTable; }
    public String getFromColumn() { return fromColumn; }
    public void setFromColumn(String fromColumn) { this.fromColumn = fromColumn; }
    public String getToColumn() { return toColumn; }
    public void setToColumn(String toColumn) { this.toColumn = toColumn; }
    public String getJoinType() { return joinType; }
    public void setJoinType(String joinType) { this.joinType = joinType; }
}
