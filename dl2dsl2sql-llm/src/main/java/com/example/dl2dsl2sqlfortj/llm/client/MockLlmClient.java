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
        // 模拟: 用户说"所有"时故意不带 WHERE，用于测试 Security 校验层
        if (userQuery != null && userQuery.contains("所有")) {
            return buildSampleDslWithoutWhere();
        }
        return buildSampleDsl();
    }

    private QueryDsl buildSampleDsl() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();

        // 简单聚合查询: 按用户统计备忘录数量
        body.setSelect(List.of(
                new SelectExpr("user_id", "用户"),
                new SelectExpr("COUNT(*)", "备忘录数量")
        ));
        body.setFrom(List.of(new FromClause("memo", "m")));

        // where: id > 0 (始终为真的筛选条件，用于通过安全校验层)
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

    private QueryDsl buildSampleDslWithoutWhere() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(
                new SelectExpr("user_id", "用户"),
                new SelectExpr("COUNT(*)", "备忘录数量")
        ));
        body.setFrom(List.of(new FromClause("memo", "m")));
        // 故意不加 where，触发 SecurityValidator 拦截
        body.setGroupBy(List.of(createGroupBy("m.user_id")));
        body.setOrderBy(List.of(createOrderBy("备忘录数量", "DESC")));
        body.setLimit(10);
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
