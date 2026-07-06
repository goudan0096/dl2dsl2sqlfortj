package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class MetadataProviderTest {

    // 这个测试描述接口契约，后续由 FileBasedMetadataProvider 实现
    // 此处先建立语义：MetadataProvider 应该提供哪些能力

    @Test
    void providerContract_shouldDefineListDomains() {
        // 当调用 listDomains() 时，返回非空的域列表
        // 每个 DomainInfo 有 name 和 description
    }

    @Test
    void providerContract_shouldDefineGetModel() {
        // 当调用 getModel("core") 时，返回该域的完整 SemanticModel
        // SemanticModel 包含 tables、relationships、security 等
    }

    @Test
    void providerContract_shouldDefineGetTableDef() {
        // 当调用 getTableDef("transactions") 时
        // 返回 TableDef（语义名=transactions, 物理名=T_TXN_DETAIL, 列定义列表）
    }

    @Test
    void providerContract_shouldDefineGetJoinPaths() {
        // 当调用 getJoinPaths("transactions", "branches") 时
        // 返回 JoinPath 列表（fromTable, toTable, joinColumns）
    }

    @Test
    void providerContract_shouldDefineRefresh() {
        // refresh() 方法不抛异常，支持热更新
    }
}
