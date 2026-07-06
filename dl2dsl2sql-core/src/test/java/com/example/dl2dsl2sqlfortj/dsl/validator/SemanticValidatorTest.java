package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.*;
import java.util.List;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

class SemanticValidatorTest {

    private MetadataProvider mp;

    @BeforeEach
    void setUp() {
        mp = new FileBasedMetadataProvider();
    }

    @Test
    void shouldPassForValidFieldReference() {
        QueryDsl dsl = buildQuery("txn.amount", "transactions", "txn");
        ValidationResult r = SemanticValidator.validate(dsl, mp);
        assertThat(r.isSuccess()).isTrue();
    }

    @Test
    void shouldFailWhenFieldNotFound() {
        QueryDsl dsl = buildQuery("txn.nonexistent_field", "transactions", "txn");
        ValidationResult r = SemanticValidator.validate(dsl, mp);
        assertThat(r.isSuccess()).isFalse();
        assertThat(r.getErrors().get(0).getCode()).isEqualTo("FIELD_NOT_FOUND");
    }

    @Test
    void shouldFailWhenTableNotFound() {
        QueryDsl dsl = buildQuery("fake.amount", "fake_table", "fake");
        ValidationResult r = SemanticValidator.validate(dsl, mp);
        assertThat(r.isSuccess()).isFalse();
        assertThat(r.getErrors().get(0).getCode()).isEqualTo("TABLE_NOT_FOUND");
    }

    private QueryDsl buildQuery(String field, String table, String alias) {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();
        body.setSelect(List.of(new SelectExpr("COUNT(*)", "cnt")));
        body.setFrom(List.of(new FromClause(table, alias)));
        FilterCondition fc = new FilterCondition();
        fc.setField(field); fc.setOp(">"); fc.setValue(0);
        FilterCondition where = new FilterCondition();
        where.setType("AND");
        where.setConditions(List.of(fc));
        body.setWhere(where);
        dsl.setQuery(body);
        return dsl;
    }
}
