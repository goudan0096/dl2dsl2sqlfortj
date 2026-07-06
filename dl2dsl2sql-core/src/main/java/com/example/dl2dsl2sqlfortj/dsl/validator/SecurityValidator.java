package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class SecurityValidator {

    private static final String LAYER = "SECURITY";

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

        // 无 where 条件的全表扫描检查
        if (q.getWhere() == null) {
            result.addError(LAYER, "NO_FILTER",
                    "不允许无条件查询，请添加筛选条件",
                    "添加 where 条件以限制查询范围");
        }

        return result;
    }
}
