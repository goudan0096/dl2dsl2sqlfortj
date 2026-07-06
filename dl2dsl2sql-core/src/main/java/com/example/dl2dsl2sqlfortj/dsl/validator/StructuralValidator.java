package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;

public class StructuralValidator {

    private static final String LAYER = "STRUCTURAL";
    private static final int MAX_LIMIT = 10000;

    public static ValidationResult validate(QueryDsl dsl) {
        if (dsl == null || dsl.getQuery() == null) {
            return ValidationResult.error(LAYER, "NULL_QUERY",
                    "Query DSL 为空", "请提供有效的查询对象");
        }
        QueryDsl.QueryBody q = dsl.getQuery();

        if (q.getSelect() == null || q.getSelect().isEmpty()) {
            return ValidationResult.error(LAYER, "MISSING_SELECT",
                    "缺少 select 子句", "请指定需要查询的字段");
        }
        if (q.getFrom() == null || q.getFrom().isEmpty()) {
            return ValidationResult.error(LAYER, "MISSING_FROM",
                    "缺少 from 子句", "请指定要查询的表");
        }

        // 筛选非法操作符
        for (SelectExpr se : q.getSelect()) {
            if (se.getExpr() != null) {
                String upper = se.getExpr().toUpperCase();
                if (upper.contains("INSERT") || upper.contains("DELETE")
                        || upper.contains("UPDATE") || upper.contains("DROP")) {
                    return ValidationResult.error(LAYER, "FORBIDDEN_OPERATION",
                            "不允许的操作: " + se.getExpr(), "仅支持 SELECT 查询");
                }
            }
        }

        // Limit 上限校验
        if (q.getLimit() != null && q.getLimit() > MAX_LIMIT) {
            return ValidationResult.error(LAYER, "LIMIT_EXCEEDED",
                    "limit 超过上限: " + q.getLimit(), "最大允许值: " + MAX_LIMIT);
        }

        return ValidationResult.success();
    }
}
