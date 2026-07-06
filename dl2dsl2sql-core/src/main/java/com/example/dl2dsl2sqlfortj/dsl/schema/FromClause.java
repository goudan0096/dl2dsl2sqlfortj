package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FromClause {
    private String table;  // 语义表名
    private String alias;  // 表别名
    private QueryDsl subQuery; // 支持子查询

    public FromClause() {}
    public FromClause(String table, String alias) { this.table = table; this.alias = alias; }
    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public QueryDsl getSubQuery() { return subQuery; }
    public void setSubQuery(QueryDsl subQuery) { this.subQuery = subQuery; }
}
