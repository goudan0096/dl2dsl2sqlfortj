package com.example.dl2dsl2sqlfortj.api.controller;

import com.example.dl2dsl2sqlfortj.metadata.provider.*;
import org.junit.jupiter.api.*;
import static org.assertj.core.api.Assertions.*;

class MetadataControllerTest {

    @Test
    void shouldListDomains() {
        MetadataController controller = new MetadataController(new FileBasedMetadataProvider());
        var domains = controller.getDomains();
        assertThat(domains).isNotEmpty();
        assertThat(domains.get(0).getName()).isEqualTo("core");
    }

    @Test
    void shouldListTables() {
        MetadataController controller = new MetadataController(new FileBasedMetadataProvider());
        var tables = controller.getTables();
        assertThat(tables).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    void shouldGetTableDef() {
        MetadataController controller = new MetadataController(new FileBasedMetadataProvider());
        var td = controller.getTable("transactions");
        assertThat(td.getSemanticName()).isEqualTo("transactions");
        assertThat(td.getPhysicalTable()).isEqualTo("T_TXN_DETAIL");
    }
}
