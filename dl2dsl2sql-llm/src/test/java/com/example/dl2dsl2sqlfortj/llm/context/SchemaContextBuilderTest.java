package com.example.dl2dsl2sqlfortj.llm.context;

import com.example.dl2dsl2sqlfortj.metadata.provider.FileBasedMetadataProvider;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

class SchemaContextBuilderTest {

    @Test
    void shouldBuildContextWithDomainInfo() {
        SchemaContextBuilder builder = new SchemaContextBuilder(new FileBasedMetadataProvider());
        String ctx = builder.buildSchemaContext("查询交易记录", "core");
        assertThat(ctx).isNotEmpty();
        assertThat(ctx).contains("transactions");
        assertThat(ctx).contains("accounts");
        assertThat(ctx).contains("branches");
        // 不应包含物理表名
        assertThat(ctx).doesNotContain("T_TXN_DETAIL");
        assertThat(ctx).doesNotContain("T_ACCOUNT");
    }

    @Test
    void shouldIncludeEnumValuesInContext() {
        SchemaContextBuilder builder = new SchemaContextBuilder(new FileBasedMetadataProvider());
        String ctx = builder.buildSchemaContext("查询", "core");
        assertThat(ctx).contains("PENDING");
        assertThat(ctx).contains("SETTLED");
    }

    @Test
    void shouldBuildContextForAllDomains() {
        SchemaContextBuilder builder = new SchemaContextBuilder(new FileBasedMetadataProvider());
        String ctx = builder.buildSchemaContext("查询", null);
        assertThat(ctx).contains("core");
    }
}
