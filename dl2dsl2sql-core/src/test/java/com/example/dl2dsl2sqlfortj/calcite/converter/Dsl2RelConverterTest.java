package com.example.dl2dsl2sqlfortj.calcite.converter;

import com.example.dl2dsl2sqlfortj.calcite.schema.*;
import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.*;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.schema.SchemaPlus;
import org.junit.jupiter.api.*;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class Dsl2RelConverterTest {

    private Dsl2RelConverter converter;
    private SchemaPlus schema;

    @BeforeEach
    void setUp() {
        FileBasedMetadataProvider mp = new FileBasedMetadataProvider();
        CalciteSchemaBuilder schemaBuilder = new CalciteSchemaBuilder(mp);
        schemaBuilder.build();
        schema = schemaBuilder.getRootSchema();
        converter = new Dsl2RelConverter(mp);
    }

    @Test
    void shouldConvertSimpleQuery() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(new SelectExpr("amount", "金额")));
        body.setFrom(List.of(new FromClause("transactions", "txn")));
        FilterCondition fc1 = new FilterCondition();
        fc1.setField("txn.amount"); fc1.setOp(">"); fc1.setValue(100);
        FilterCondition fc2 = new FilterCondition();
        fc2.setField("txn.amount"); fc2.setOp("<"); fc2.setValue(1000);
        FilterCondition where = new FilterCondition();
        where.setType("AND"); where.setConditions(List.of(fc1, fc2));
        body.setWhere(where);
        body.setLimit(10);
        dsl.setQuery(body);

        RelNode rel = converter.convert(dsl, schema);
        assertThat(rel).isNotNull();
    }

    @Test
    void shouldConvertToListPlan() throws Exception {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(new SelectExpr("branch_name", "分行")));
        body.setFrom(List.of(new FromClause("branches", "br")));
        dsl.setQuery(body);

        // 验证能生成 RelNode（不抛异常即可）
        RelNode rel = converter.convert(dsl, schema);
        assertThat(rel).isNotNull();
    }
}
