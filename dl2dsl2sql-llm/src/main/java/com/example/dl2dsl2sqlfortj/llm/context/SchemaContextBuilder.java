package com.example.dl2dsl2sqlfortj.llm.context;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.stereotype.Component;
import java.util.stream.Collectors;

@Component
public class SchemaContextBuilder {

    private final MetadataProvider metadataProvider;

    public SchemaContextBuilder(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    /**
     * 构建 Schema 上下文，注入 LLM Prompt。
     * 只暴露语义名、业务别名、枚举值，不暴露物理表名。
     */
    public String buildSchemaContext(String userQuery, String domainName) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("## 数据库Schema上下文\n\n");

        if (domainName != null) {
            SemanticModel model = metadataProvider.getModel(domainName);
            ctx.append("当前主题域: ").append(domainName).append("\n\n");
            for (TableDef td : model.getTables()) {
                appendTableSummary(ctx, td);
            }
        } else {
            ctx.append("可用主题域:\n");
            for (DomainInfo di : metadataProvider.listDomains()) {
                ctx.append("- ").append(di.getName()).append(": ").append(di.getDescription()).append("\n");
            }
            ctx.append("\n所有表:\n");
            for (TableSummary ts : metadataProvider.getAllTableSummaries()) {
                ctx.append("### ").append(ts.getSemanticName());
                if (ts.getDescription() != null) {
                    ctx.append(" (").append(ts.getDescription()).append(")");
                }
                ctx.append("\n");
                ctx.append("字段: ").append(String.join(", ", ts.getColumnNames())).append("\n\n");
            }
        }
        return ctx.toString();
    }

    private void appendTableSummary(StringBuilder ctx, TableDef td) {
        ctx.append("### ").append(td.getSemanticName());
        if (td.getDescription() != null) {
            ctx.append(" (").append(td.getDescription()).append(")");
        }
        if (td.getBusinessAliases() != null && !td.getBusinessAliases().isEmpty()) {
            ctx.append(" [别名: ").append(String.join(", ", td.getBusinessAliases())).append("]");
        }
        ctx.append("\n");

        for (ColumnDef col : td.getColumns()) {
            ctx.append("- ").append(col.getSemanticName())
               .append(" (").append(col.getType()).append(")");
            if (col.getDescription() != null) {
                ctx.append(" - ").append(col.getDescription());
            }
            if (col.getBusinessAliases() != null && !col.getBusinessAliases().isEmpty()) {
                ctx.append(" [别名: ").append(String.join(", ", col.getBusinessAliases())).append("]");
            }
            if (col.getEnumValues() != null && !col.getEnumValues().isEmpty()) {
                ctx.append(" [可选值: ").append(String.join(", ", col.getEnumValues())).append("]");
            }
            ctx.append("\n");
        }

        // Join 路径
        if (td.getRelationships() != null && !td.getRelationships().isEmpty()) {
            ctx.append("关联: ");
            ctx.append(td.getRelationships().stream()
                    .map(r -> r.getTargetTable() + " (通过 " + r.getJoinColumn() + ")")
                    .collect(Collectors.joining(", ")));
            ctx.append("\n");
        }
        ctx.append("\n");
    }
}
