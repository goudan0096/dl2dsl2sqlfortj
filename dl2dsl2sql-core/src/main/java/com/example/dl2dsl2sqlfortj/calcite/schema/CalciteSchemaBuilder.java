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

    public CalciteSchemaBuilder(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
        this.typeFactory = new JavaTypeFactoryImpl();
    }

    @PostConstruct
    public void build() {
        this.rootSchema = Frameworks.createRootSchema(true);
        for (TableSummary summary : metadataProvider.getAllTableSummaries()) {
            TableDef td = metadataProvider.getTableDef(summary.getSemanticName());
            RelDataType rowType = buildRowType(td);
            SemanticTable table = new SemanticTable(td.getPhysicalTable(), rowType);
            rootSchema.add(td.getSemanticName(), table);
        }
    }

    private RelDataType buildRowType(TableDef td) {
        RelDataTypeFactory.Builder builder = new RelDataTypeFactory.Builder(typeFactory);
        for (ColumnDef col : td.getColumns()) {
            SqlTypeName calciteType = mapType(col.getType());
            builder.add(col.getSemanticName(), typeFactory.createSqlType(calciteType));
        }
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

    public RelDataType getTableRowType(String semanticTableName) {
        TableDef td = metadataProvider.getTableDef(semanticTableName);
        return buildRowType(td);
    }

    /** 内部类：将语义表暴露为 Calcite Table */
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
