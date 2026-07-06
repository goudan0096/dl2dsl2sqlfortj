package com.example.dl2dsl2sqlfortj.calcite.schema;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.apache.calcite.jdbc.JavaTypeFactoryImpl;
import org.apache.calcite.rel.type.RelDataType;
import org.apache.calcite.rel.type.RelDataTypeFactory;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.schema.impl.AbstractTable;
import org.apache.calcite.sql.type.SqlTypeName;
import org.apache.calcite.tools.Frameworks;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.*;

@Component
public class CalciteSchemaBuilder {

    private final MetadataProvider metadataProvider;
    private final RelDataTypeFactory typeFactory;
    private SchemaPlus rootSchema;
    /** 语义表名 → 语义列名 → 物理列名 */
    private final Map<String, Map<String, String>> semanticToPhysicalColumns = new LinkedHashMap<>();

    public CalciteSchemaBuilder(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
        this.typeFactory = new JavaTypeFactoryImpl();
    }

    @PostConstruct
    public void build() {
        this.rootSchema = Frameworks.createRootSchema(true);
        for (TableSummary summary : metadataProvider.getAllTableSummaries()) {
            TableDef td = metadataProvider.getTableDef(summary.getSemanticName());
            // 使用语义列名构建 rowType（Calcite 列名与 DSL 字段名一致）
            RelDataType rowType = buildRowType(td);
            // 但在 schema 中用物理表名注册（生成的 SQL 会使用物理表名）
            SemanticTable table = new SemanticTable(td.getPhysicalTable(), rowType);
            rootSchema.add(td.getPhysicalTable(), table);
        }
    }

    private RelDataType buildRowType(TableDef td) {
        RelDataTypeFactory.Builder builder = new RelDataTypeFactory.Builder(typeFactory);
        Map<String, String> colMap = new LinkedHashMap<>();
        for (ColumnDef col : td.getColumns()) {
            SqlTypeName calciteType = mapType(col.getType());
            // Calcite 列使用语义名（DSL 引用时的名字）
            builder.add(col.getSemanticName(), typeFactory.createSqlType(calciteType));
            colMap.put(col.getSemanticName(), col.getPhysicalName());
        }
        semanticToPhysicalColumns.put(td.getSemanticName(), colMap);
        return builder.build();
    }

    public static SqlTypeName mapType(String metadataType) {
        String upper = metadataType.toUpperCase().replaceAll("\\(.*\\)", "");
        return switch (upper) {
            case "VARCHAR", "CHAR", "TEXT", "CLOB" -> SqlTypeName.VARCHAR;
            case "BIGINT" -> SqlTypeName.BIGINT;
            case "INTEGER", "INT" -> SqlTypeName.INTEGER;
            case "DECIMAL", "NUMERIC" -> SqlTypeName.DECIMAL;
            case "DOUBLE", "FLOAT" -> SqlTypeName.DOUBLE;
            case "DATE" -> SqlTypeName.DATE;
            case "TIMESTAMP" -> SqlTypeName.TIMESTAMP;
            case "BOOLEAN", "BOOL" -> SqlTypeName.BOOLEAN;
            default -> SqlTypeName.ANY;
        };
    }

    public SchemaPlus getRootSchema() { return rootSchema; }

    /** 获取物理列名映射 */
    public Map<String, String> getColumnMapping(String semanticTableName) {
        return semanticToPhysicalColumns.getOrDefault(semanticTableName, Collections.emptyMap());
    }

    /** 语义表名 → 物理表名 */
    public String getPhysicalTableName(String semanticTableName) {
        return metadataProvider.getTableDef(semanticTableName).getPhysicalTable();
    }

    static class SemanticTable extends AbstractTable {
        private final String physicalName;
        private final RelDataType rowType;

        SemanticTable(String physicalName, RelDataType rowType) {
            this.physicalName = physicalName;
            this.rowType = rowType;
        }

        @Override
        public RelDataType getRowType(RelDataTypeFactory typeFactory) {
            return rowType;
        }

        public String getPhysicalName() { return physicalName; }
    }
}
