package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class GroupByClause {
    private String field;  // 字段引用
    private String expr;   // 或表达式

    public GroupByClause() {}
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getExpr() { return expr; }
    public void setExpr(String expr) { this.expr = expr; }
    public String toGroupKey() { return field != null ? field : expr; }
}
