# DL2DSL2SQL 设计方案

> 日期: 2026-07-06
> 状态: 设计完成
> 场景: 金融业务数据查询

---

## 1. 概述

### 1.1 目标

构建一个 **自然语言 → JSON DSL → SQL** 的查询引擎，服务于金融业务的数据分析场景。

### 1.2 核心约束

| 约束 | 说明 |
|------|------|
| DL→SQL 无幻觉 | LLM 输出经过四层确定性校验，Schema 注入限制 LLM 可见域 |
| 元数据接口化 | 表元数据以文件形式提供，通过 `MetadataProvider` 接口访问，支持后期切换为 DB/配置中心 |
| 多数据库 | Oracle 和 MySQL，方言差异由 Calcite 内置 `SqlDialect` 处理 |

### 1.3 关键选型

| 选型项 | 决定 |
|--------|------|
| 架构模式 | 语义模型驱动 (Semantic Model + Calcite) |
| DSL 形式 | JSON 结构化 DSL |
| DSL→SQL 引擎 | Apache Calcite |
| 元数据格式 | YAML (按主题域分文件) |
| LLM 集成 | `LlmClient` 接口 + Schema 上下文注入 |
| 用户交互 | REST API 核心 + 可选多轮对话 |

---

## 2. 整体架构

```
┌──────────────────────────────────────────────────────────────────┐
│                         入口层 (API Layer)                        │
│  QueryController: POST /api/query                                │
│  ConversationController: POST /api/conversations                 │
│  MetadataController: GET /api/metadata/tables                    │
└──────────────────────────┬───────────────────────────────────────┘
                           │
┌──────────────────────────▼───────────────────────────────────────┐
│                     编排层 (Orchestration)                        │
│  QueryOrchestrator: 串联全流程                                   │
│    1. NL + Schema上下文 → 拼装 Prompt                             │
│    2. 调用 LLM → 生成 JSON DSL (结构化输出)                      │
│    3. DSL SchemaValidator → 四层校验                              │
│    4. DSL2SqlCompiler → Calcite → SQL                             │
│    5. SqlExecutor → JDBC 执行 → 结果封装                          │
└──────────────────────────┬───────────────────────────────────────┘
                           │
┌──────────────────────────▼───────────────────────────────────────┐
│                     核心层 (Core Engine)                          │
│  ┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐  │
│  │ SchemaValidator   │ │ Calcite Engine   │ │ MetadataProvider │  │
│  │ (四层校验)        │ │ RelNode → SQL    │ │ (接口 + 文件实现)│  │
│  └──────────────────┘ └──────────────────┘ └──────────────────┘  │
└───────────────────────────────────────────────────────────────────┘
                           │
┌──────────────────────────▼───────────────────────────────────────┐
│                     基础设施 (Infrastructure)                      │
│  LlmClient | JDBC Template | Metadata Files (YAML)               │
└───────────────────────────────────────────────────────────────────┘
```

**分层原则**：
- **入口层** 处理 HTTP 请求/响应
- **编排层** 持有会话状态，串联流程
- **核心层** 无状态，全部依赖 `MetadataProvider` 接口
- **基础设施** 可替换实现

---

## 3. JSON DSL Schema

### 3.1 设计原则

- **表名=语义名**：JSON DSL 引用业务表名，不暴露物理表名
- **字段必带来源**：`txn.amount` 格式，消除模糊性
- **条件用表达式树**：`{field, op, value}` 三元组构成的 AND/OR 树
- **别名可后引**：`select` 中定义的别名可在 `orderBy` 和 `having` 中引用
- **支持子查询**：`from`/`joins` 中可嵌套完整 query 对象

### 3.2 示例

```json
{
  "query": {
    "select": [
      { "expr": "branch_name",       "alias": "分行" },
      { "expr": "COUNT(*)",          "alias": "笔数" },
      { "expr": "SUM(amount)",       "alias": "交易总额" }
    ],
    "from": [
      { "table": "transactions",     "alias": "txn" }
    ],
    "joins": [
      { "type": "LEFT", "table": "branches", "alias": "br",
        "on": { "left": "txn.branch_id", "op": "=", "right": "br.id" } }
    ],
    "where": {
      "type": "AND",
      "conditions": [
        { "field": "txn.amount",  "op": ">",  "value": 1000000 },
        { "field": "txn.date",    "op": "BETWEEN", "value": ["2024-01-01", "2024-03-31"] },
        { "field": "txn.status",  "op": "IN",  "value": ["SETTLED", "VERIFIED"] }
      ]
    },
    "groupBy": [
      { "field": "txn.branch_id" },
      { "expr": "br.region" }
    ],
    "having": {
      "conditions": [
        { "field": "SUM(amount)", "op": ">", "value": 50000000 }
      ]
    },
    "orderBy": [
      { "field": "交易总额", "dir": "DESC" }
    ],
    "limit": 100
  }
}
```

### 3.3 支持能力

- 多表 JOIN (INNER/LEFT/RIGHT)
- 聚合 + GROUP BY + HAVING
- 排序 + 分页
- 子查询嵌套
- AND/OR/NOT 条件组合

---

## 4. 元数据层

### 4.1 文件组织

```
src/main/resources/metadata/
├── domains.yml              # 主题域注册
├── core/
│   ├── transactions.model.yml
│   └── accounts.model.yml
├── risk/
│   └── risk_control.model.yml
└── customer/
    └── customer.model.yml
```

### 4.2 模型文件格式

```yaml
domain: core
semanticName: transactions          # 语义表名 (LLM 可见)
physicalTable: T_TXN_DETAIL         # 物理表名 (Calcite 使用)
description: "交易明细表"
businessAliases: ["转账记录", "交易流水"]

columns:
  - semanticName: id
    physicalName: TXN_ID
    type: BIGINT
    primaryKey: true
    description: "交易ID"

  - semanticName: amount
    physicalName: TXN_AMOUNT
    type: DECIMAL(20,2)
    nullable: false
    description: "交易金额"
    businessAliases: ["金额", "交易额"]

  - semanticName: status
    physicalName: TXN_STATUS
    type: VARCHAR(20)
    enumValues: ["PENDING", "SETTLED", "VERIFIED", "CANCELLED"]
    businessAliases: ["状态"]

  - semanticName: branch_id
    physicalName: BRANCH_ID
    type: BIGINT
    foreignKey:
      table: branches
      column: id

relationships:
  - name: belongs_to_account
    type: MANY_TO_ONE
    targetTable: accounts
    joinColumn: account_id

security:
  sensitiveColumns: ["payer_name", "payee_name"]
  forbidWrite: true
```

### 4.3 MetadataProvider 接口

```java
public interface MetadataProvider {
    List<DomainInfo> listDomains();
    SemanticModel getModel(String domainName);
    List<TableSummary> getAllTableSummaries();
    TableDef getTableDef(String semanticTableName);
    List<JoinPath> getJoinPaths(String fromTable, String toTable);
    void refresh();
}
```

**实现策略**：
- 默认：`FileBasedMetadataProvider`（启动时加载 YAML）
- 未来：`DbBasedMetadataProvider`、`ConfigCenterMetadataProvider` 等

### 4.4 消费方

| 消费方 | 用途 |
|--------|------|
| LLM Prompt 组装 | `getAllTableSummaries()` + `getModel()` 生成 Schema 上下文 |
| SchemaValidator | `getTableDef()` + `getJoinPaths()` 校验字段/表/Join 存在性 |
| Calcite Schema 构建 | `getTableDef()` 构建 RelDataType，映射物理表 |

---

## 5. 防幻觉校验管道

四层确定性校验，全为非 AI 的规则引擎：

```
JSON DSL
  ↓
Layer 1: 结构校验 → JSON Schema + 必填检查 + DML 拦截
  ↓
Layer 2: 语义校验 → 表/字段存在性 + 别名引用 + 类型匹配
  ↓
Layer 3: 关系校验 → Join 合法性 + 笛卡尔积检测 (Calcite SqlValidator)
  ↓
Layer 4: 安全校验 → 敏感列脱敏 + Limit 上限 + 写保护
  ↓
进入 Calcite SQL 生成
```

### Layer 1: 结构校验
- JSON Schema 验证（字段类型、完整性）
- 必填字段检查（select、from 非空）
- 操作类型检查（禁止 INSERT/UPDATE/DELETE/DROP）
- 工具：Jackson Schema Validator

### Layer 2: 语义校验
- 表存在性：每个 table 名在元数据中存在
- 字段存在性：每个 field 在所属表的列定义中存在
- 别名引用：orderBy 引用的别名在 select 中已定义
- 类型匹配：操作符与字段类型兼容
- 工具：MetadataProvider + 自定义校验器

### Layer 3: 关系校验
- Join 合法性：两表间存在元数据声明的路径
- 字段兼容性：ON 条件两边字段类型兼容
- 笛卡尔积检测：from 多表但无 join 条件则拒绝/警告
- 工具：Calcite SqlValidator（基于元数据构建的 Schema）

### Layer 4: 安全校验
- 敏感列检测：引用则标记为脱敏
- 数据量控制：limit 强制上限（默认 max 10000）
- 写保护：配置了 `forbidWrite: true` 的表拒绝 DML
- 计算保护：无 where 条件则拒绝
- 工具：MetadataProvider + 安全规则配置

### 校验失败返回

```json
{
  "success": false,
  "error": {
    "layer": "SEMANTIC",
    "code": "FIELD_NOT_FOUND",
    "message": "表 `transactions` 中不存在字段 `amt`",
    "suggestion": "可用字段: id, amount, date, status, branch_id, ..."
  }
}
```

---

## 6. Calcite 集成

### 6.1 三步流程

```
元数据文件 → CalciteSchemaBuilder → Calcite Schema
                                          ↓
JSON DSL → Dsl2RelConverter → Calcite RelNode
                                    ↓
                              RelToSqlConverter
                                    ↓
                         Oracle SQL / MySQL SQL
```

### 6.2 CalciteSchemaBuilder

- 启动时执行 `@PostConstruct`
- 将元数据中的语义表/字段/关系构建为 Calcite 的 `RelDataType` 和 Schema
- 缓存供 Validator 和 RelBuilder 使用
- 类型映射：

| 元数据 type | Calcite SqlTypeName |
|------------|-------------------|
| VARCHAR(n) | VARCHAR |
| BIGINT | BIGINT |
| DECIMAL(p,s) | DECIMAL |
| DATE | DATE |
| TIMESTAMP | TIMESTAMP |
| BOOLEAN | BOOLEAN |

### 6.3 Dsl2RelConverter

JSON DSL 节点到 Calcite API 的确定性映射（无 AI 参与）：

| JSON DSL 节点 | Calcite API |
|--------------|-------------|
| `from: [{table, alias}]` | `RelBuilder.scan(table).as(alias)` |
| `select: [{expr, alias}]` | `RelBuilder.project(...)` |
| `joins: [{type, table, on}]` | `RelBuilder.join(JoinRelType, ...)` |
| `where: {conditions}` | `RelBuilder.filter(RexNode)` |
| `groupBy: [{field}]` | `RelBuilder.aggregate(groupKey, ...)` |
| `having: {conditions}` | `RelBuilder.filter(...)` (after aggregate) |
| `orderBy: [{field, dir}]` | `RelBuilder.sort(...)` |
| `limit: N` | `RelBuilder.limit(N)` |

### 6.4 方言适配

- Oracle: `OracleSqlDialect.DEFAULT`
- MySQL: `MysqlSqlDialect.DEFAULT`
- 方言差异（标识符引号、分页语法、函数名）由 Calcite 内置处理

### 6.5 优化规则（白名单）

```java
HepProgram.of(
    FilterReduceExpressionsRule.INSTANCE,  // 谓词简化
    ProjectMergeRule.INSTANCE,             // 投影合并
    JoinPushThroughJoinRule.INSTANCE,      // Join 重排
    SortProjectTransposeRule.INSTANCE      // 排序提前
);
```

---

## 7. LLM 集成

### 7.1 Prompt 结构

```
系统指令 (System Prompt)
  - 角色：金融数据查询 DSL 生成器
  - 输出格式：严格按 JSON Schema
  - 禁止：编造表名/字段名/枚举值
  - 金融规则：金额单位、日期格式、SQL 注入防护
      ↓
Schema 上下文 (动态注入)
  - 当前主题域的表摘要
  - 字段列表 + 业务别名 + 枚举值
  - 可用 Join 路径
      ↓
用户输入
  - 自然语言查询
```

### 7.2 关键抽象

```java
public interface LlmClient {
    QueryDsl generateDsl(
        String systemPrompt,
        String schemaContext,
        String userQuery
    );
}

public interface SchemaContextBuilder {
    String buildSchemaContext(String userQuery, DomainContext domain);
}
```

### 7.3 多轮对话

```java
public class ConversationContext {
    private String currentDomainId;
    private List<DslExchange> history;    // 结构化存储，非原始文本
    private int maxHistorySize = 5;

    public String buildContextualHint() { ... }
}
```

### 7.4 防幻觉策略总结

| 防线 | 位置 | 机制 |
|------|------|------|
| 第 0 道 | LLM 调用前 | Schema 上下文注入，LLM 只知语义名不知物理名 |
| 第 1 道 | DSL 生成后 | 四层确定性校验管道 |
| 第 2 道 | Calcite | SqlValidator 类型检查 + 关系检查 |
| 第 3 道 | SQL 执行前 | 安全规则（写保护、脱敏、Limit 上限） |

---

## 8. 模块划分

### 8.1 Maven 模块

```
dl2dsl2sqlfortj/
├── dl2dsl2sql-core/         # 核心引擎（DSL Schema, Validator, Calcite 集成）
├── dl2dsl2sql-metadata/      # 元数据层（MetadataProvider 接口 + 文件实现）
├── dl2dsl2sql-llm/           # LLM 客户端（LlmClient 接口 + OpenAI 实现）
├── dl2dsl2sql-api/           # REST API + 编排层
└── dl2dsl2sql-app/           # Spring Boot 启动模块（组装所有模块）
```

### 8.2 模块依赖

```
dl2dsl2sql-app → dl2dsl2sql-api → dl2dsl2sql-core → dl2dsl2sql-metadata
                              → dl2dsl2sql-llm
```

### 8.3 包结构

```
com.example.dl2dsl2sqlfortj
├── api/                  # Controller + DTO
│   ├── controller/
│   └── dto/
├── orchestration/        # QueryOrchestrator + ConversationManager
├── dsl/                  # JSON DSL Schema 定义 + 校验
│   ├── schema/           # QueryDsl, SelectExpr, FilterCondition 等
│   └── validator/        # 四层校验实现
├── calcite/              # Calcite 集成
│   ├── schema/           # CalciteSchemaBuilder
│   ├── converter/        # Dsl2RelConverter
│   └── dialect/          # SqlDialectAdapter
├── metadata/             # 元数据接口 + 文件实现
│   ├── provider/         # MetadataProvider 接口
│   └── model/            # SemanticModel, TableDef, ColumnDef 等
├── llm/                  # LLM 客户端
│   ├── client/           # LlmClient 接口 + 实现
│   └── context/          # SchemaContextBuilder
├── executor/             # SQL 执行器
└── config/               # Spring Boot 自动配置
```

---

## 9. 数据流

### 9.1 完整请求生命周期

```
1. 用户请求 POST /api/query
   Body: { "query": "按分行统计上季度大额转账", "domain": "core" }

2. QueryOrchestrator.execute()
   ├── 2.1 SchemaContextBuilder.build(query, domain)
   │        → 从 MetadataProvider 获取 core 域的表摘要
   │        → 拼装 Schema 上下文文本
   ├── 2.2 LlmClient.generateDsl(systemPrompt, schemaContext, query)
   │        → 返回 QueryDsl 对象
   ├── 2.3 SchemaValidator.validate(queryDsl)
   │        → 四层校验，失败则返回错误
   ├── 2.4 Dsl2RelConverter.convert(queryDsl, schema)
   │        → 返回 Calcite RelNode
   ├── 2.5 SqlDialectAdapter.toSql(relNode, dbType)
   │        → 返回目标数据库 SQL
   └── 2.6 SqlExecutor.execute(sql, dbType)
            → 返回查询结果

3. 返回结果
   {
     "success": true,
     "data": { "columns": [...], "rows": [...], "totalRows": 42 },
     "meta": { "generatedSql": "SELECT ...", "executionMs": 125 }
   }
```

### 9.2 错误路径

```
LLM 返回非法 DSL
  → Layer 1 结构校验拦截
    → 返回 { success: false, error: { layer: "STRUCTURAL", ... } }

LLM 编造了不存在的字段 "txn.amt"
  → Layer 2 语义校验拦截
    → 返回 { success: false, error: { layer: "SEMANTIC",
         message: "字段 'amt' 不存在，是否指 'amount'？" } }

用户请求无 where 条件的全表扫描
  → Layer 4 安全校验拦截
    → 返回 { success: false, error: { layer: "SECURITY",
         message: "不允许无条件查询，请添加筛选条件" } }
```

---

## 10. 测试策略

| 测试层级 | 范围 | 工具 |
|---------|------|------|
| 单元测试 | 每个 Validator、Converter、MetadataProvider | JUnit 5 + Mockito |
| JSON DSL 回归测试 | 固定 NL 输入 → 期望 JSON DSL 输出（黄金数据集） | JUnit 5 + 参数化测试 |
| Calcite 集成测试 | 给定 JSON DSL → 验证生成的 SQL 正确性 | H2 内存数据库 |
| 元数据加载测试 | 验证所有 YAML 文件可解析、格式正确 | JUnit 5 |
| E2E 测试 | 完整 NL → SQL → 执行流程 | Spring Boot Test + H2 |
| 方言测试 | 相同 DSL → Oracle/MySQL 方言输出对比 | 参数化测试 |

---

## 11. 待定项与未来扩展

### 11.1 待定
- LLM 提供商选择（OpenAI / Claude / 本地模型）—— 通过 `LlmClient` 接口支持切换
- 是否需要意图识别步骤（先判断用户查询属于哪个域，再注入对应 Schema）—— 预留 `SchemaContextBuilder` 扩展点

### 11.2 未来扩展
- 元数据热更新（`MetadataProvider.refresh()` 已预留）
- 查询缓存（相同 DSL hash → 缓存 SQL）
- 查询结果可视化组件
- 多数据源路由（同一查询跨 Oracle + MySQL）
- 自然语言解释生成（反向：SQL → 中文描述）
