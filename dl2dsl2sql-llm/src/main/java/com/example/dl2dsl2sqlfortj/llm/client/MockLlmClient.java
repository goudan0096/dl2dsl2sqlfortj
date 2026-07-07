package com.example.dl2dsl2sqlfortj.llm.client;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
@ConditionalOnProperty(name = "app.llm.provider", havingValue = "mock", matchIfMissing = true)
public class MockLlmClient implements LlmClient {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery) {
        return build(userQuery != null ? userQuery : "");
    }

    private QueryDsl build(String q) {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody b = new QueryDsl.QueryBody();

        // ---- 选表 ----
        boolean isTodo = match(q, "todo", "待办", "任务");
        String table = isTodo ? "todo" : "memo";
        String alias = isTodo ? "t" : "m";
        String userCol = isTodo ? "assignee_id" : "user_id";

        // ---- 意图识别 ----
        boolean wantStats = match(q, "统计", "数量", "计数", "多少", "几个", "按", "每个", "各");
        boolean wantAll = match(q, "所有", "全部", "全量");
        boolean wantList = match(q, "有哪些", "列出", "查看", "查询", "列表", "找") || (!wantStats && !wantAll);
        boolean wantFullScan = wantAll && !wantStats; // 无聚合的"全部"=全表扫描(拦截)

        // ---- SELECT ----
        List<SelectExpr> select = new ArrayList<>();
        if (wantStats) {
            if (match(q, "用户", "谁")) select.add(new SelectExpr(alias + "." + userCol, "用户"));
            if (match(q, "状态"))     select.add(new SelectExpr(alias + ".status", "状态"));
            if (match(q, "标题"))     select.add(new SelectExpr(alias + ".title", "标题"));
            select.add(new SelectExpr("COUNT(*)", "数量"));
        } else {
            if (match(q, "标题"))     select.add(new SelectExpr(alias + ".title", "标题"));
            if (match(q, "状态"))     select.add(new SelectExpr(alias + ".status", "状态"));
            if (match(q, "用户", "谁")) select.add(new SelectExpr(alias + "." + userCol, "用户"));
            if (select.isEmpty())     select.add(new SelectExpr(alias + ".title", "标题"));
        }
        b.setSelect(select);
        b.setFrom(List.of(new FromClause(table, alias)));

        // ---- WHERE ----
        if (!wantFullScan) {
            List<FilterCondition> conds = new ArrayList<>();
            if (!wantAll) {
                if (match(q, "用户1", "用户 1", "第一个")) conds.add(leaf(alias + "." + userCol, "=", 1));
                else if (match(q, "用户2", "用户 2"))       conds.add(leaf(alias + "." + userCol, "=", 2));
                else if (match(q, "用户4", "用户 4"))       conds.add(leaf(alias + "." + userCol, "=", 4));
                if (match(q, "未完成", "没做"))              conds.add(leaf(alias + ".status", "!=", "COMPLETED"));
                else if (match(q, "已完成", "完成"))        conds.add(leaf(alias + ".status", "=", "COMPLETED"));
            }
            if (conds.isEmpty() && !wantAll) conds.add(leaf(alias + ".id", ">", 0));
            if (!conds.isEmpty()) b.setWhere(conds.size() == 1 ? conds.get(0) : compound("AND", conds));
        }

        // ---- GROUP BY ----
        if (wantStats) {
            List<GroupByClause> gb = new ArrayList<>();
            if (match(q, "用户", "谁")) gb.add(gbCol(alias + "." + userCol));
            if (match(q, "状态"))      gb.add(gbCol(alias + ".status"));
            if (match(q, "标题"))      gb.add(gbCol(alias + ".title"));
            if (!gb.isEmpty()) b.setGroupBy(gb);
        }

        // ---- ORDER BY ----
        if (match(q, "倒序", "降序", "从高到低", "从多到少", "最多", "最少"))
            b.setOrderBy(List.of(orderBy("数量", "DESC")));
        else if (match(q, "排序", "正序", "升序"))
            b.setOrderBy(List.of(orderBy("数量", "ASC")));

        // ---- LIMIT ----
        if (wantFullScan) { /* 不加 LIMIT, 触发安全拦截 */ }
        else if (match(q, "前10", "前十", "top10", "top 10")) b.setLimit(10);
        else if (match(q, "前5", "前五", "top5"))              b.setLimit(5);
        else if (match(q, "前20", "top20"))                    b.setLimit(20);
        else b.setLimit(10);

        dsl.setQuery(b);
        return dsl;
    }

    private boolean match(String q, String... kws) {
        for (String kw : kws) if (q.contains(kw)) return true;
        return false;
    }

    private FilterCondition leaf(String f, String op, Object v) {
        FilterCondition c = new FilterCondition(); c.setField(f); c.setOp(op); c.setValue(v); return c;
    }

    private FilterCondition compound(String type, List<FilterCondition> conds) {
        FilterCondition c = new FilterCondition(); c.setType(type); c.setConditions(conds); return c;
    }

    private GroupByClause gbCol(String f) {
        GroupByClause g = new GroupByClause(); g.setField(f); return g;
    }

    private OrderByClause orderBy(String f, String d) {
        OrderByClause o = new OrderByClause(); o.setField(f); o.setDir(d); return o;
    }
}
