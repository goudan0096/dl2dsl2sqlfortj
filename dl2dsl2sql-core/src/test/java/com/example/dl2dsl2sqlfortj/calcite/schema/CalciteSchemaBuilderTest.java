package com.example.dl2dsl2sqlfortj.calcite.schema;

import com.example.dl2dsl2sqlfortj.metadata.provider.*;
import org.apache.calcite.schema.SchemaPlus;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

class CalciteSchemaBuilderTest {

    private CalciteSchemaBuilder builder;

    @BeforeEach
    void setUp() {
        builder = new CalciteSchemaBuilder(new FileBasedMetadataProvider());
        builder.build();
    }

    @Test
    void shouldBuildSchemaWithAllTables() {
        SchemaPlus schema = builder.getRootSchema();
        assertThat(schema.getTableNames()).contains("transactions", "accounts", "branches");
    }

    @Test
    void shouldMapColumnTypes() {
        assertThat(CalciteSchemaBuilder.mapType("VARCHAR(20)")).isEqualTo(
                org.apache.calcite.sql.type.SqlTypeName.VARCHAR);
        assertThat(CalciteSchemaBuilder.mapType("BIGINT")).isEqualTo(
                org.apache.calcite.sql.type.SqlTypeName.BIGINT);
        assertThat(CalciteSchemaBuilder.mapType("DECIMAL(20,2)")).isEqualTo(
                org.apache.calcite.sql.type.SqlTypeName.DECIMAL);
    }
}
