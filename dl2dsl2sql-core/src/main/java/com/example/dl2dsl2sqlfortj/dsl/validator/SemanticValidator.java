package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class SemanticValidator {

    private static final String LAYER = "SEMANTIC";

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();
        // 收集所有表别名→语义名
        Map<String, String> aliasToTable = new HashMap<>();
        for (FromClause fc : q.getFrom()) {
            if (fc.getTable() != null) {
                aliasToTable.put(fc.getAlias() != null ? fc.getAlias() : fc.getTable(), fc.getTable());
            }
        }
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                if (jc.getTable() != null) {
                    aliasToTable.put(jc.getAlias() != null ? jc.getAlias() : jc.getTable(), jc.getTable());
                }
            }
        }

        // 收集 select 中定义的别名
        Set<String> selectAliases = new HashSet<>();
        for (SelectExpr se : q.getSelect()) {
            if (se.getAlias() != null) selectAliases.add(se.getAlias());
        }

        // 校验表存在性
        for (Map.Entry<String, String> entry : aliasToTable.entrySet()) {
            try {
                metadataProvider.getTableDef(entry.getValue());
            } catch (IllegalArgumentException e) {
                return ValidationResult.error(LAYER, "TABLE_NOT_FOUND",
                        "语义表不存在: " + entry.getValue(),
                        "可用表: " + metadataProvider.getAllTableSummaries().stream()
                                .map(TableSummary::getSemanticName).toList());
            }
        }

        // 校验字段存在性（where 条件中的叶子节点）
        if (q.getWhere() != null) {
            ValidationResult r = validateConditionFields(q.getWhere(), aliasToTable, metadataProvider);
            if (!r.isSuccess()) return r;
        }

        // 校验 groupBy 字段
        if (q.getGroupBy() != null) {
            for (GroupByClause gb : q.getGroupBy()) {
                if (gb.getField() != null) {
                    ValidationResult r = validateField(gb.getField(), aliasToTable, metadataProvider);
                    if (!r.isSuccess()) return r;
                }
            }
        }

        // 校验 orderBy 引用（可以是字段或 select 别名）
        if (q.getOrderBy() != null) {
            for (OrderByClause ob : q.getOrderBy()) {
                String ref = ob.getField();
                if (selectAliases.contains(ref)) continue; // 引用别名，合法
                if (ref.contains(".")) {
                    ValidationResult r = validateField(ref, aliasToTable, metadataProvider);
                    if (!r.isSuccess()) return r;
                }
            }
        }

        return ValidationResult.success();
    }

    private static ValidationResult validateConditionFields(FilterCondition cond,
            Map<String, String> aliasToTable, MetadataProvider mp) {
        if (cond.isLeaf()) {
            return validateField(cond.getField(), aliasToTable, mp);
        }
        if (cond.isCompound() && cond.getConditions() != null) {
            for (FilterCondition sub : cond.getConditions()) {
                ValidationResult r = validateConditionFields(sub, aliasToTable, mp);
                if (!r.isSuccess()) return r;
            }
        }
        return ValidationResult.success();
    }

    private static ValidationResult validateField(String qualifiedField,
            Map<String, String> aliasToTable, MetadataProvider mp) {
        String[] parts = qualifiedField.split("\\.");
        if (parts.length != 2) {
            // 不带表前缀的字段，暂不严格校验
            return ValidationResult.success();
        }
        String alias = parts[0];
        String fieldName = parts[1];
        String tableName = aliasToTable.get(alias);
        if (tableName == null) {
            return ValidationResult.error(LAYER, "ALIAS_NOT_FOUND",
                    "表别名不存在: " + alias, "可用别名: " + aliasToTable.keySet());
        }
        try {
            TableDef td = mp.getTableDef(tableName);
            boolean fieldExists = td.getColumns().stream()
                    .anyMatch(c -> c.getSemanticName().equals(fieldName));
            if (!fieldExists) {
                List<String> available = td.getColumns().stream()
                        .map(ColumnDef::getSemanticName).toList();
                return ValidationResult.error(LAYER, "FIELD_NOT_FOUND",
                        "表 `" + tableName + "` 中不存在字段 `" + fieldName + "`",
                        "可用字段: " + String.join(", ", available));
            }
        } catch (IllegalArgumentException e) {
            return ValidationResult.error(LAYER, "TABLE_NOT_FOUND",
                    "表不存在: " + tableName, "");
        }
        return ValidationResult.success();
    }
}
