package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class QueryDsl {
    @JsonProperty("query")
    private QueryBody query;

    public QueryBody getQuery() { return query; }
    public void setQuery(QueryBody query) { this.query = query; }

    public static class QueryBody {
        private List<SelectExpr> select;
        private List<FromClause> from;
        private List<JoinClause> joins;
        private FilterCondition where;
        private List<GroupByClause> groupBy;
        private FilterCondition having;
        private List<OrderByClause> orderBy;
        private Integer limit;

        public List<SelectExpr> getSelect() { return select; }
        public void setSelect(List<SelectExpr> select) { this.select = select; }
        public List<FromClause> getFrom() { return from; }
        public void setFrom(List<FromClause> from) { this.from = from; }
        public List<JoinClause> getJoins() { return joins; }
        public void setJoins(List<JoinClause> joins) { this.joins = joins; }
        public FilterCondition getWhere() { return where; }
        public void setWhere(FilterCondition where) { this.where = where; }
        public List<GroupByClause> getGroupBy() { return groupBy; }
        public void setGroupBy(List<GroupByClause> groupBy) { this.groupBy = groupBy; }
        public FilterCondition getHaving() { return having; }
        public void setHaving(FilterCondition having) { this.having = having; }
        public List<OrderByClause> getOrderBy() { return orderBy; }
        public void setOrderBy(List<OrderByClause> orderBy) { this.orderBy = orderBy; }
        public Integer getLimit() { return limit; }
        public void setLimit(Integer limit) { this.limit = limit; }
    }
}
