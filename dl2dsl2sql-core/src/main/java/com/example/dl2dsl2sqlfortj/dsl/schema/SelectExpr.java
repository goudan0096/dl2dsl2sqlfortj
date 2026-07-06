package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SelectExpr {
    private String expr;   // 字段名或聚合表达式，如 "amount", "COUNT(*)", "SUM(amount)"
    private String alias;  // 别名, 如 "交易总额"

    public SelectExpr() {}
    public SelectExpr(String expr, String alias) { this.expr = expr; this.alias = alias; }
    public String getExpr() { return expr; }
    public void setExpr(String expr) { this.expr = expr; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
}
