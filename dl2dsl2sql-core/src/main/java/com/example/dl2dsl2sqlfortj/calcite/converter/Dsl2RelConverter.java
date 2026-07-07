package com.example.dl2dsl2sqlfortj.calcite.converter;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.ColumnDef;
import com.example.dl2dsl2sqlfortj.metadata.model.TableDef;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.apache.calcite.plan.hep.HepPlanner;
import org.apache.calcite.plan.hep.HepProgramBuilder;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.rel.core.JoinRelType;
import org.apache.calcite.rel.rules.CoreRules;
import org.apache.calcite.rex.RexNode;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.sql.SqlOperator;
import org.apache.calcite.sql.fun.SqlStdOperatorTable;
import org.apache.calcite.tools.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class Dsl2RelConverter {

    private final MetadataProvider metadataProvider;

    public Dsl2RelConverter(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    public RelNode convert(QueryDsl dsl, SchemaPlus schema) {
        FrameworkConfig config = Frameworks.newConfigBuilder()
                .defaultSchema(schema)
                .build();
        RelBuilder builder = RelBuilder.create(config);
        QueryDsl.QueryBody q = dsl.getQuery();

        // 字段名→当前输入中位置的映射
        List<String> fieldNames = new ArrayList<>();

        // 1. Scan from 表 (语义名→物理名)
        for (FromClause fc : q.getFrom()) {
            String physicalName = metadataProvider.getTableDef(fc.getTable()).getPhysicalTable();
            builder.scan(physicalName);
            if (fc.getAlias() != null) builder.as(fc.getAlias());
            // 记录字段
            TableDef td = metadataProvider.getTableDef(fc.getTable());
            for (ColumnDef col : td.getColumns()) {
                fieldNames.add(col.getSemanticName());
            }
        }

        // 2. Join
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                String physicalName = metadataProvider.getTableDef(jc.getTable()).getPhysicalTable();
                builder.scan(physicalName);
                if (jc.getAlias() != null) builder.as(jc.getAlias());
                // 记录 join 表的字段
                TableDef td = metadataProvider.getTableDef(jc.getTable());
                for (ColumnDef col : td.getColumns()) {
                    fieldNames.add(col.getSemanticName());
                }
                // 构建 Join 条件（使用位置索引）
                RexNode joinCondition = buildJoinCondition(builder, jc.getOn(), fieldNames);
                builder.join(mapJoinType(jc.getType()), joinCondition);
            }
        }

        // 3. Filter (where)
        if (q.getWhere() != null) {
            builder.filter(buildRexNode(builder, q.getWhere(), fieldNames));
        }

        // 4. Aggregate or Project
        if (q.getGroupBy() != null && !q.getGroupBy().isEmpty()
                || hasAggregation(q.getSelect())) {
            builder.aggregate(
                    buildGroupKey(builder, q.getGroupBy(), fieldNames),
                    buildAggCalls(builder, q.getSelect(), fieldNames));
            // 聚合后重建字段名列表: group key fields + agg call aliases
            List<String> postAggFields = new ArrayList<>();
            if (q.getGroupBy() != null) {
                for (GroupByClause gb : q.getGroupBy()) {
                    postAggFields.add(gb.getField() != null ? fieldName(gb.getField()) : gb.getExpr());
                }
            }
            for (SelectExpr sel : q.getSelect()) {
                if (sel.getExpr() != null && hasAggregation(List.of(sel))) {
                    postAggFields.add(sel.getAlias() != null ? sel.getAlias() : sel.getExpr());
                }
            }
            fieldNames = postAggFields;
        } else {
            builder.project(buildProjection(builder, q.getSelect(), fieldNames));
        }

        // 5. Having
        if (q.getHaving() != null) {
            builder.filter(buildRexNode(builder, q.getHaving(), fieldNames));
        }

        // 6. Sort
        if (q.getOrderBy() != null && !q.getOrderBy().isEmpty()) {
            builder.sort(buildSort(builder, q.getOrderBy(), fieldNames));
        }

        // 7. Limit
        if (q.getLimit() != null) {
            builder.limit(0, q.getLimit());
        }

        RelNode relNode = builder.build();

        // 优化
        HepProgramBuilder hepBuilder = new HepProgramBuilder();
        hepBuilder.addRuleInstance(CoreRules.FILTER_REDUCE_EXPRESSIONS);
        hepBuilder.addRuleInstance(CoreRules.PROJECT_MERGE);
        HepPlanner planner = new HepPlanner(hepBuilder.build());
        planner.setRoot(relNode);
        return planner.findBestExp();
    }

    private boolean hasAggregation(List<SelectExpr> selects) {
        return selects.stream().anyMatch(s -> s.getExpr() != null &&
                (s.getExpr().toUpperCase().contains("COUNT")
                || s.getExpr().toUpperCase().contains("SUM")
                || s.getExpr().toUpperCase().contains("AVG")
                || s.getExpr().toUpperCase().contains("MAX")
                || s.getExpr().toUpperCase().contains("MIN")));
    }

    private RelBuilder.GroupKey buildGroupKey(RelBuilder builder, List<GroupByClause> groupBy,
                                               List<String> fieldNames) {
        if (groupBy == null || groupBy.isEmpty()) return builder.groupKey();
        List<RexNode> nodes = new ArrayList<>();
        for (GroupByClause gb : groupBy) {
            if (gb.getField() != null) {
                nodes.add(fieldRef(builder, gb.getField(), fieldNames));
            }
        }
        return builder.groupKey(nodes);
    }

    private List<RelBuilder.AggCall> buildAggCalls(RelBuilder builder, List<SelectExpr> selects,
                                                    List<String> fieldNames) {
        List<RelBuilder.AggCall> calls = new ArrayList<>();
        for (SelectExpr sel : selects) {
            String expr = sel.getExpr();
            if (expr != null && hasAggregation(List.of(sel))) {
                calls.add(parseAggCall(builder, expr, sel.getAlias(), fieldNames));
            }
        }
        return calls;
    }

    private RelBuilder.AggCall parseAggCall(RelBuilder builder, String expr, String alias,
                                             List<String> fieldNames) {
        String upper = expr.toUpperCase().trim();
        String field = extractField(expr);
        if (upper.startsWith("COUNT(")) {
            if ("*".equals(field)) return builder.countStar(alias);
            return builder.count(false, alias, fieldRef(builder, field, fieldNames));
        } else if (upper.startsWith("SUM(")) {
            return builder.sum(false, alias, fieldRef(builder, field, fieldNames));
        } else if (upper.startsWith("AVG(")) {
            return builder.avg(false, alias, fieldRef(builder, field, fieldNames));
        }
        return builder.count(false, alias, fieldRef(builder, field, fieldNames));
    }

    private String extractField(String expr) {
        int start = expr.indexOf('(');
        int end = expr.indexOf(')');
        if (start >= 0 && end > start) {
            return expr.substring(start + 1, end).trim();
        }
        return expr;
    }

    private List<RexNode> buildProjection(RelBuilder builder, List<SelectExpr> selects,
                                           List<String> fieldNames) {
        List<RexNode> nodes = new ArrayList<>();
        for (SelectExpr sel : selects) {
            if (sel.getExpr() != null) {
                nodes.add(fieldRef(builder, sel.getExpr(), fieldNames));
            }
        }
        return nodes;
    }

    private RexNode buildJoinCondition(RelBuilder builder, JoinCondition on, List<String> fieldNames) {
        return builder.call(SqlStdOperatorTable.EQUALS,
                fieldRef(builder, on.getLeft(), fieldNames, 0),
                fieldRef(builder, on.getRight(), fieldNames, 1));
    }

    private RexNode buildRexNode(RelBuilder builder, FilterCondition cond, List<String> fieldNames) {
        if (cond.isCompound()) {
            List<RexNode> operands = new ArrayList<>();
            for (FilterCondition sub : cond.getConditions()) {
                operands.add(buildRexNode(builder, sub, fieldNames));
            }
            SqlOperator op = switch (cond.getType()) {
                case "AND" -> SqlStdOperatorTable.AND;
                case "OR" -> SqlStdOperatorTable.OR;
                default -> SqlStdOperatorTable.AND;
            };
            return builder.call(op, operands);
        } else if (cond.isLeaf()) {
            String fieldName = fieldName(cond.getField());
            RexNode fieldRef = fieldRef(builder, cond.getField(), fieldNames);
            return builder.call(mapOperator(cond.getOp()), fieldRef, literalRex(builder, cond.getValue()));
        }
        return null;
    }

    private SqlOperator mapOperator(String op) {
        return switch (op) {
            case ">" -> SqlStdOperatorTable.GREATER_THAN;
            case "<" -> SqlStdOperatorTable.LESS_THAN;
            case "=" -> SqlStdOperatorTable.EQUALS;
            case ">=" -> SqlStdOperatorTable.GREATER_THAN_OR_EQUAL;
            case "<=" -> SqlStdOperatorTable.LESS_THAN_OR_EQUAL;
            case "!=" -> SqlStdOperatorTable.NOT_EQUALS;
            case "IN" -> SqlStdOperatorTable.IN;
            default -> SqlStdOperatorTable.EQUALS;
        };
    }

    private RexNode literalRex(RelBuilder builder, Object value) {
        if (value instanceof Number num) {
            return builder.literal(num);
        }
        return builder.literal(String.valueOf(value));
    }

    private List<RexNode> buildSort(RelBuilder builder, List<OrderByClause> orderBy,
                                     List<String> fieldNames) {
        return orderBy.stream().map(ob -> {
            RexNode fieldRef = fieldRef(builder, ob.getField(), fieldNames);
            return "DESC".equalsIgnoreCase(ob.getDir()) ? builder.desc(fieldRef) : fieldRef;
        }).toList();
    }

    // ---- field resolution helpers ----

    /** 从 "alias.field" 提取字段名部分 */
    private String fieldName(String qualified) {
        String[] parts = qualified.split("\\.");
        return parts[parts.length - 1];
    }

    /** 按字段名在当前输入中查找位置 */
    private int findFieldIndex(String fieldName, List<String> fieldNames) {
        int idx = fieldNames.indexOf(fieldName);
        if (idx >= 0) return idx;
        // 模糊匹配: 取纯字段名（无表前缀）
        String shortName = fieldName(fieldName);
        for (int i = 0; i < fieldNames.size(); i++) {
            if (fieldNames.get(i).equals(shortName)) return i;
        }
        throw new IllegalArgumentException(
            "field [" + fieldName + "] not found; input fields are: " + fieldNames);
    }

    /** 给 WHERE/SELECT/ORDER BY 中的字段引用获取 RexNode */
    private RexNode fieldRef(RelBuilder builder, String qualified, List<String> fieldNames) {
        return builder.field(findFieldIndex(qualified, fieldNames));
    }

    /** JOIN ON 条件中的字段引用 (带 inputOrdinal: 0=left, 1=right) */
    private RexNode fieldRef(RelBuilder builder, String qualified, List<String> fieldNames, int inputOrdinal) {
        String name = fieldName(qualified);
        // 在 join 构建时，fieldNames 包含了所有已扫描表的字段
        // 左表字段在前，右表字段在后
        // 简化处理: 直接用 qualified 查找索引
        return builder.field(2, inputOrdinal, name);
    }

    private JoinRelType mapJoinType(JoinType t) {
        return switch (t) {
            case LEFT -> JoinRelType.LEFT;
            case RIGHT -> JoinRelType.RIGHT;
            case INNER -> JoinRelType.INNER;
        };
    }
}
