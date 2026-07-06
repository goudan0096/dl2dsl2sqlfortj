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
        // 开发阶段：返回一个固定的、合法的 JSON DSL，用于验证后端管道
        // 生产阶段：替换为真实 LLM 调用（OpenAiLlmClient 等）
        return buildSampleDsl();
    }

    private QueryDsl buildSampleDsl() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();

        body.setSelect(List.of(
                new SelectExpr("branch_name", "分行"),
                new SelectExpr("COUNT(*)", "笔数"),
                new SelectExpr("SUM(amount)", "交易总额")
        ));
        body.setFrom(List.of(new FromClause("transactions", "txn")));

        JoinClause join = new JoinClause();
        join.setType(JoinType.LEFT);
        join.setTable("branches");
        join.setAlias("br");
        join.setOn(new JoinCondition("txn.branch_id", "=", "br.id"));
        body.setJoins(List.of(join));

        FilterCondition amountFilter = new FilterCondition();
        amountFilter.setField("txn.amount"); amountFilter.setOp(">"); amountFilter.setValue(1000000);

        FilterCondition where = new FilterCondition();
        where.setType("AND");
        where.setConditions(List.of(amountFilter));
        body.setWhere(where);

        body.setGroupBy(List.of(
                createGroupBy("txn.branch_id"),
                createGroupByExpr("br.region")));

        body.setOrderBy(List.of(createOrderBy("交易总额", "DESC")));
        body.setLimit(100);

        dsl.setQuery(body);
        return dsl;
    }

    private GroupByClause createGroupBy(String field) {
        GroupByClause gb = new GroupByClause();
        gb.setField(field);
        return gb;
    }

    private GroupByClause createGroupByExpr(String expr) {
        GroupByClause gb = new GroupByClause();
        gb.setExpr(expr);
        return gb;
    }

    private OrderByClause createOrderBy(String field, String dir) {
        OrderByClause ob = new OrderByClause();
        ob.setField(field);
        ob.setDir(dir);
        return ob;
    }
}
