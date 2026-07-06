package com.example.dl2dsl2sqlfortj.calcite.converter;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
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

        // 1. Scan from 表
        for (FromClause fc : q.getFrom()) {
            builder.scan(fc.getTable());
            if (fc.getAlias() != null) builder.as(fc.getAlias());
        }

        // 2. Join
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                builder.scan(jc.getTable());
                if (jc.getAlias() != null) builder.as(jc.getAlias());
                // 构建 Join 条件
                RexNode joinCondition = buildJoinCondition(builder, jc.getOn());
                builder.join(mapJoinType(jc.getType()), joinCondition);
            }
        }

        // 3. Filter (where)
        if (q.getWhere() != null) {
            builder.filter(buildRexNode(builder, q.getWhere()));
        }

        // 4. Aggregate (groupBy + aggregate in select)
        if (q.getGroupBy() != null && !q.getGroupBy().isEmpty()
                || hasAggregation(q.getSelect())) {
            builder.aggregate(
                    buildGroupKey(builder, q.getGroupBy()),
                    buildAggCalls(builder, q.getSelect(), q.getGroupBy()));
        } else {
            // 普通 project
            builder.project(buildProjection(builder, q.getSelect()));
        }

        // 5. Having (post-aggregate filter)
        if (q.getHaving() != null) {
            builder.filter(buildRexNode(builder, q.getHaving()));
        }

        // 6. Sort
        if (q.getOrderBy() != null && !q.getOrderBy().isEmpty()) {
            builder.sort(buildSort(builder, q.getOrderBy()));
        }

        // 7. Limit
        if (q.getLimit() != null) {
            builder.limit(0, q.getLimit());
        }

        RelNode relNode = builder.build();

        // 应用优化规则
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

    private RelBuilder.GroupKey buildGroupKey(RelBuilder builder, List<GroupByClause> groupBy) {
        if (groupBy == null || groupBy.isEmpty()) return builder.groupKey();
        List<RexNode> nodes = new ArrayList<>();
        for (GroupByClause gb : groupBy) {
            if (gb.getField() != null) {
                String[] parts = gb.getField().split("\\.");
                nodes.add(builder.field(parts[parts.length - 1]));
            }
        }
        return builder.groupKey(nodes);
    }

    private List<RelBuilder.AggCall> buildAggCalls(RelBuilder builder,
            List<SelectExpr> selects, List<GroupByClause> groupBy) {
        List<RelBuilder.AggCall> calls = new ArrayList<>();
        for (SelectExpr sel : selects) {
            String expr = sel.getExpr();
            if (expr != null && hasAggregation(List.of(sel))) {
                calls.add(parseAggCall(builder, expr, sel.getAlias()));
            } else {
                // 非聚合字段在 groupBy 中处理
            }
        }
        return calls;
    }

    private RelBuilder.AggCall parseAggCall(RelBuilder builder, String expr, String alias) {
        String upper = expr.toUpperCase().trim();
        String field = extractField(expr);
        // Simple aggregation parsing: COUNT(*), SUM(amount), AVG(amount), etc.
        if (upper.startsWith("COUNT(")) {
            if ("*".equals(field)) {
                return builder.countStar(alias);
            }
            return builder.count(false, alias, builder.field(field));
        } else if (upper.startsWith("SUM(")) {
            return builder.sum(false, alias, builder.field(field));
        } else if (upper.startsWith("AVG(")) {
            return builder.avg(false, alias, builder.field(field));
        }
        return builder.count(false, alias, builder.field(field));
    }

    private String extractField(String expr) {
        int start = expr.indexOf('(');
        int end = expr.indexOf(')');
        if (start >= 0 && end > start) {
            return expr.substring(start + 1, end).trim();
        }
        return expr;
    }

    private List<RexNode> buildProjection(RelBuilder builder, List<SelectExpr> selects) {
        List<RexNode> nodes = new ArrayList<>();
        for (SelectExpr sel : selects) {
            if (sel.getExpr() != null) {
                String[] parts = sel.getExpr().split("\\.");
                nodes.add(builder.field(parts[parts.length - 1]));
            }
        }
        return nodes;
    }

    private RexNode buildJoinCondition(RelBuilder builder, JoinCondition on) {
        String[] leftParts = on.getLeft().split("\\.");
        String[] rightParts = on.getRight().split("\\.");
        return builder.call(SqlStdOperatorTable.EQUALS,
                builder.field(2 + 1, 0, leftParts[leftParts.length - 1]), // simplified mapping
                builder.field(2 + 1, 1, rightParts[rightParts.length - 1]));
        // Note: 实际实现需要追索字段在 join 输入中的确切位置
        // 这里使用简化版本，完整实现需维护 alias→field offset 映射
    }

    private RexNode buildRexNode(RelBuilder builder, FilterCondition cond) {
        if (cond.isCompound()) {
            List<RexNode> operands = new ArrayList<>();
            for (FilterCondition sub : cond.getConditions()) {
                operands.add(buildRexNode(builder, sub));
            }
            SqlOperator op = switch (cond.getType()) {
                case "AND" -> SqlStdOperatorTable.AND;
                case "OR" -> SqlStdOperatorTable.OR;
                default -> SqlStdOperatorTable.AND;
            };
            return builder.call(op, operands);
        } else if (cond.isLeaf()) {
            String[] parts = cond.getField().split("\\.");
            RexNode fieldRef = builder.field(parts[parts.length - 1]);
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

    private List<RexNode> buildSort(RelBuilder builder, List<OrderByClause> orderBy) {
        return orderBy.stream().map(ob -> {
            RexNode fieldRef = builder.field(ob.getField());
            return "DESC".equalsIgnoreCase(ob.getDir()) ? builder.desc(fieldRef) : fieldRef;
        }).toList();
    }

    private JoinRelType mapJoinType(JoinType t) {
        return switch (t) {
            case LEFT -> JoinRelType.LEFT;
            case RIGHT -> JoinRelType.RIGHT;
            case INNER -> JoinRelType.INNER;
        };
    }
}
