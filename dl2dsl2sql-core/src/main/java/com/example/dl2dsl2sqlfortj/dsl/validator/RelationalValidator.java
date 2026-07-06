package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class RelationalValidator {

    private static final String LAYER = "RELATIONAL";

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();

        // 笛卡尔积检测: 多个 from 表但无 join
        if (q.getFrom().size() > 1 && (q.getJoins() == null || q.getJoins().isEmpty())) {
            return ValidationResult.error(LAYER, "CARTESIAN_PRODUCT",
                    "多表查询必须指定 join 条件", "请添加 joins 子句");
        }

        // Join 合法性校验
        if (q.getJoins() != null) {
            // 构建 from 中声明的表集合
            Set<String> fromTables = new HashSet<>();
            for (FromClause fc : q.getFrom()) {
                fromTables.add(fc.getTable());
            }

            for (JoinClause jc : q.getJoins()) {
                String joinTable = jc.getTable();
                if (joinTable == null) continue;

                // 检查 join 表与 from 表之间有无合法路径
                boolean hasPath = false;
                for (String ft : fromTables) {
                    List<JoinPath> paths = metadataProvider.getJoinPaths(ft, joinTable);
                    if (!paths.isEmpty()) { hasPath = true; break; }
                }
                if (!hasPath) {
                    return ValidationResult.error(LAYER, "INVALID_JOIN",
                            "表 `" + joinTable + "` 与查询中的表之间无合法 Join 路径",
                            "请在元数据中声明表间关系，或检查表名是否正确");
                }
                fromTables.add(joinTable); // joined table now available for further joins
            }
        }

        return ValidationResult.success();
    }
}
