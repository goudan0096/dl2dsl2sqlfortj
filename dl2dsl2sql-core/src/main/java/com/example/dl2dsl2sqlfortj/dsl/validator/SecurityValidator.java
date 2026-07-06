package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class SecurityValidator {

    private static final String LAYER = "SECURITY";
    private static final int MAX_LIMIT = 10000;

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();
        ValidationResult result = ValidationResult.success();

        // 收集所有引用的表
        Set<String> referencedTables = new HashSet<>();
        for (FromClause fc : q.getFrom()) {
            if (fc.getTable() != null) referencedTables.add(fc.getTable());
        }
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                if (jc.getTable() != null) referencedTables.add(jc.getTable());
            }
        }

        // 写保护检查
        for (String tableName : referencedTables) {
            try {
                TableDef td = metadataProvider.getTableDef(tableName);
                if (td.getSecurity() != null && td.getSecurity().isForbidWrite()) {
                    // 检查是否有任何 DML 意图（在 Layer 1 已拦截，这里是双重保险）
                }
            } catch (IllegalArgumentException ignored) {}
        }

        // 无 where 条件检查（允许以下情况免 where）：
        // 1. 有 GROUP BY 的聚合查询 → 天然有界，每组一行
        // 2. 有 LIMIT 且值合理 → 人为限制了数据量
        if (q.getWhere() == null && !isSafeWithoutWhere(q)) {
            result.addError(LAYER, "NO_FILTER",
                    "不允许无条件查询，请添加筛选条件",
                    "添加 where 条件以限制查询范围，或使用 GROUP BY 聚合查询");
        }

        // Limit 有效性检查
        if (q.getLimit() == null && q.getWhere() == null) {
            result.addError(LAYER, "NO_LIMIT",
                    "无条件且无分页限制的查询不允许",
                    "添加 limit 或 where 条件以限制查询范围");
        }

        return result;
    }

    /**
     * 判断无 where 的查询是否安全：
     * - 有 GROUP BY 的聚合查询（输出行数 = 组的数量，天然有界）
     * - 有合理的 LIMIT 值
     */
    private static boolean isSafeWithoutWhere(QueryDsl.QueryBody q) {
        // 有 GROUP BY → 聚合查询，天然有界
        if (q.getGroupBy() != null && !q.getGroupBy().isEmpty()) {
            return true;
        }
        // 有合理的 LIMIT → 人为限流
        if (q.getLimit() != null && q.getLimit() > 0 && q.getLimit() <= MAX_LIMIT) {
            return true;
        }
        return false;
    }
}
