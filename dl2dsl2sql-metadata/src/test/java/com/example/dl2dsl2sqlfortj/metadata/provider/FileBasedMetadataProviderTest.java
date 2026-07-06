package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class FileBasedMetadataProviderTest {

    private FileBasedMetadataProvider provider;

    @BeforeEach
    void setUp() {
        provider = new FileBasedMetadataProvider();
    }

    @Test
    void listDomains_shouldReturnCoreDomain() {
        List<DomainInfo> domains = provider.listDomains();
        assertThat(domains).isNotEmpty();
        assertThat(domains).extracting(DomainInfo::getName).contains("core");
    }

    @Test
    void getModel_shouldReturnTransactionsTable() {
        SemanticModel model = provider.getModel("core");
        assertThat(model.getTables()).isNotEmpty();
        assertThat(model.getTables()).extracting(TableDef::getSemanticName)
                .contains("transactions");
    }

    @Test
    void getTableDef_shouldMapSemanticNameToPhysicalTable() {
        TableDef txn = provider.getTableDef("transactions");
        assertThat(txn.getSemanticName()).isEqualTo("transactions");
        assertThat(txn.getPhysicalTable()).isEqualTo("T_TXN_DETAIL");
        assertThat(txn.getColumns()).hasSizeGreaterThan(0);
    }

    @Test
    void getTableDef_shouldIncludeColumnDetails() {
        TableDef txn = provider.getTableDef("transactions");
        ColumnDef amount = txn.getColumns().stream()
                .filter(c -> c.getSemanticName().equals("amount"))
                .findFirst().orElseThrow();
        assertThat(amount.getPhysicalName()).isEqualTo("TXN_AMOUNT");
        assertThat(amount.getType()).isEqualTo("DECIMAL(20,2)");
        assertThat(amount.getBusinessAliases()).contains("金额", "交易额");
    }

    @Test
    void getTableDef_shouldIncludeEnumValues() {
        TableDef txn = provider.getTableDef("transactions");
        ColumnDef status = txn.getColumns().stream()
                .filter(c -> c.getSemanticName().equals("status"))
                .findFirst().orElseThrow();
        assertThat(status.getEnumValues())
                .contains("PENDING", "SETTLED", "VERIFIED", "CANCELLED");
    }

    @Test
    void getTableDef_shouldIncludeSecurityConfig() {
        TableDef txn = provider.getTableDef("transactions");
        assertThat(txn.getSecurity().getSensitiveColumns())
                .contains("payer_name", "payee_name");
        assertThat(txn.getSecurity().isForbidWrite()).isTrue();
    }

    @Test
    void getJoinPaths_shouldReturnPathBetweenRelatedTables() {
        List<JoinPath> paths = provider.getJoinPaths("transactions", "branches");
        assertThat(paths).isNotEmpty();
        JoinPath path = paths.get(0);
        assertThat(path.getFromTable()).isEqualTo("transactions");
        assertThat(path.getToTable()).isEqualTo("branches");
    }

    @Test
    void getJoinPaths_forUnrelatedTables_shouldReturnEmpty() {
        List<JoinPath> paths = provider.getJoinPaths("transactions", "nonexistent");
        assertThat(paths).isEmpty();
    }

    @Test
    void getJoinPaths_reverseDirection_shouldSwapColumnsForOneToMany() {
        List<JoinPath> paths = provider.getJoinPaths("branches", "transactions");
        assertThat(paths).isNotEmpty();
        JoinPath path = paths.get(0);
        assertThat(path.getFromColumn()).isEqualTo("id");
        assertThat(path.getToColumn()).isEqualTo("branch_id");
    }

    @Test
    void getAllTableSummaries_shouldReturnAllTables() {
        List<TableSummary> summaries = provider.getAllTableSummaries();
        assertThat(summaries).hasSizeGreaterThanOrEqualTo(3);
        // 验证每个 summary 有语义名和列信息
        summaries.forEach(s -> {
            assertThat(s.getSemanticName()).isNotBlank();
            assertThat(s.getColumnNames()).isNotEmpty();
        });
    }
}
