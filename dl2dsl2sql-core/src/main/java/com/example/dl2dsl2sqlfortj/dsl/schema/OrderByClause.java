package com.example.dl2dsl2sqlfortj.dsl.schema;

public class OrderByClause {
    private String field; // 字段引用或 select 别名
    private String dir;   // "ASC" | "DESC"

    public OrderByClause() {}
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getDir() { return dir; }
    public void setDir(String dir) { this.dir = dir; }
}
