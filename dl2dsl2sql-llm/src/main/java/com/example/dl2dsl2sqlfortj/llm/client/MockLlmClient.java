package com.example.dl2dsl2sqlfortj.llm.client;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class MockLlmClient implements LlmClient {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery) {
        // "所有" → 无 WHERE 但有 GROUP BY 的聚合查询（合法聚合场景）
        if (userQuery != null && userQuery.contains("所有")) {
            return buildAggregationWithoutWhere();
        }
        // "全部" → 无 WHERE 无 GROUP BY 的全表扫描（触发安全拦截）
        if (userQuery != null && userQuery.contains("全部")) {
            return buildFullScanNoFilter();
        }
        return buildAggregationWithWhere();
    }

    /** 正常聚合查询：WHERE + GROUP BY + LIMIT */
    private QueryDsl buildAggregationWithWhere() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(
                new SelectExpr("user_id", "用户"),
                new SelectExpr("COUNT(*)", "备忘录数量")
        ));
        body.setFrom(List.of(new FromClause("memo", "m")));
        FilterCondition idFilter = new FilterCondition();
        idFilter.setField("m.id"); idFilter.setOp(">"); idFilter.setValue(0);
        FilterCondition where = new FilterCondition();
        where.setType("AND");
        where.setConditions(List.of(idFilter));
        body.setWhere(where);
        body.setGroupBy(List.of(createGroupBy("m.user_id")));
        body.setOrderBy(List.of(createOrderBy("备忘录数量", "DESC")));
        body.setLimit(10);
        dsl.setQuery(body);
        return dsl;
    }

    /** "按用户统计所有备忘录" — 无 WHERE, 但有 GROUP BY + LIMIT, 合法聚合 */
    private QueryDsl buildAggregationWithoutWhere() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(
                new SelectExpr("user_id", "用户"),
                new SelectExpr("COUNT(*)", "备忘录数量")
        ));
        body.setFrom(List.of(new FromClause("memo", "m")));
        // 无 WHERE, 但 GROUP BY 聚合查询天然有界，安全
        body.setGroupBy(List.of(createGroupBy("m.user_id")));
        body.setOrderBy(List.of(createOrderBy("备忘录数量", "DESC")));
        body.setLimit(10);
        dsl.setQuery(body);
        return dsl;
    }

    /** "查询全部备忘录" — 无 WHERE, 无 GROUP BY, 无 LIMIT → 触发安全拦截 */
    private QueryDsl buildFullScanNoFilter() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(
                new SelectExpr("title", "标题"),
                new SelectExpr("user_id", "用户")
        ));
        body.setFrom(List.of(new FromClause("memo", "m")));
        // 无 WHERE, 无 GROUP BY, 无 LIMIT → 全表扫描，触发安全拦截
        dsl.setQuery(body);
        return dsl;
    }

    private GroupByClause createGroupBy(String field) {
        GroupByClause gb = new GroupByClause();
        gb.setField(field);
        return gb;
    }

    private OrderByClause createOrderBy(String field, String dir) {
        OrderByClause ob = new OrderByClause();
        ob.setField(field);
        ob.setDir(dir);
        return ob;
    }
}
