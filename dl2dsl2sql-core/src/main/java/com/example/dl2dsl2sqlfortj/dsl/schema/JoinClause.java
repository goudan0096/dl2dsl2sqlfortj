package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class JoinClause {
    private JoinType type;
    private String table;
    private String alias;
    private JoinCondition on;
    private QueryDsl subQuery;

    public JoinType getType() { return type; }
    public void setType(JoinType type) { this.type = type; }
    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public JoinCondition getOn() { return on; }
    public void setOn(JoinCondition on) { this.on = on; }
    public QueryDsl getSubQuery() { return subQuery; }
    public void setSubQuery(QueryDsl subQuery) { this.subQuery = subQuery; }
}
