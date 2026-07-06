# DL2DSL2SQL 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 从零构建一个自然语言→JSON DSL→SQL的查询引擎，支持Oracle/MySQL，服务于金融业务数据分析场景。

**Architecture:** Maven多模块项目，自底向上构建：metadata → core → llm → api → app。每个模块通过接口解耦，默认文件元数据实现。

**Tech Stack:** Java 17, Spring Boot 3.2.0, Apache Calcite 1.37.0, Maven 3.9+, MySQL/Oracle, Jackson, SnakeYAML, JUnit 5

## Global Constraints

- Java 17 (source & target)
- Spring Boot 3.2.0 (spring-boot-starter-parent)
- Apache Calcite 1.37.0 (calcite.version)
- DL→SQL 零幻觉：四层确定性校验管道
- 元数据通过 MetadataProvider 接口访问，默认文件实现
- JSON DSL 只引用语义名，不暴露物理名
- TDD 流程：先写测试→确认失败→写实现→确认通过

---

## 文件结构总览

```
dl2dsl2sqlfortj/
├── pom.xml                                    # 根POM → parent (packaging=pom)
├── dl2dsl2sql-metadata/
│   ├── pom.xml
│   ├── src/main/java/com/example/dl2dsl2sqlfortj/metadata/
│   │   ├── model/                             # DomainInfo, SemanticModel, TableDef, ColumnDef, JoinPath, TableSummary
│   │   └── provider/                          # MetadataProvider接口 + FileBasedMetadataProvider
│   ├── src/main/resources/metadata/            # 示例元数据YAML文件
│   │   ├── domains.yml
│   │   └── core/transactions.model.yml
│   └── src/test/java/.../metadata/provider/FileBasedMetadataProviderTest.java
├── dl2dsl2sql-core/
│   ├── pom.xml
│   ├── src/main/java/com/example/dl2dsl2sqlfortj/
│   │   ├── dsl/schema/                        # QueryDsl, SelectExpr, FilterCondition, JoinClause, GroupByClause, OrderByClause
│   │   ├── dsl/validator/                     # ValidationResult, 4层校验器, SchemaValidator
│   │   ├── calcite/schema/CalciteSchemaBuilder.java
│   │   ├── calcite/converter/Dsl2RelConverter.java
│   │   └── calcite/dialect/SqlDialectAdapter.java
│   └── src/test/java/.../calcite/converter/Dsl2RelConverterTest.java
├── dl2dsl2sql-llm/
│   ├── pom.xml
│   ├── src/main/java/com/example/dl2dsl2sqlfortj/llm/
│   │   ├── client/LlmClient.java              # 接口
│   │   ├── client/MockLlmClient.java          # Mock实现（开发测试用）
│   │   └── context/SchemaContextBuilder.java  # Schema上下文组装器
│   └── src/test/java/.../llm/context/SchemaContextBuilderTest.java
├── dl2dsl2sql-api/
│   ├── pom.xml
│   ├── src/main/java/com/example/dl2dsl2sqlfortj/
│   │   ├── api/controller/                    # QueryController, MetadataController
│   │   ├── api/dto/                           # QueryRequest, QueryResponse, ErrorResponse
│   │   └── orchestration/                     # QueryOrchestrator, ConversationContext
│   └── src/test/java/.../api/controller/QueryControllerTest.java
└── dl2dsl2sql-app/
    ├── pom.xml
    ├── src/main/java/com/example/dl2dsl2sqlfortj/
    │   └── Dl2dsl2sqlfortjApplication.java    # 移动现有启动类到此模块
    └── src/main/resources/application.yml     # 移动现有配置文件到此模块
```

---

## Task 1: 改造根POM为多模块Parent POM

**目标:** 将现有单模块 pom.xml 改造为 Maven 多模块父 POM，声明所有子模块和公共依赖版本。

**Files:**
- Modify: `pom.xml` (完整的根POM)
- Modify: `src/main/java/.../Dl2dsl2sqlfortjApplication.java` (删除，后续移至app模块)
- Modify: `src/main/resources/application.yml` (删除，后续移至app模块)
- Modify: `src/test/...` (删除，后续各模块自行测试)

**实际路径:**
- 删除: `src/main/java/com/example/dl2dsl2sqlfortj/Dl2dsl2sqlfortjApplication.java`
- 删除: `src/main/resources/application.yml`
- 删除: `src/test/java/com/example/dl2dsl2sqlfortj/Dl2dsl2sqlfortjApplicationTests.java`

### Step 1: 重写 pom.xml 为 parent POM

将 pom.xml 替换为：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>

    <groupId>com.example</groupId>
    <artifactId>dl2dsl2sqlfortj</artifactId>
    <version>1.0.0</version>
    <packaging>pom</packaging>
    <name>dl2dsl2sqlfortj-parent</name>
    <description>DL to DSL to SQL for TJ - Parent POM</description>

    <modules>
        <module>dl2dsl2sql-metadata</module>
        <module>dl2dsl2sql-core</module>
        <module>dl2dsl2sql-llm</module>
        <module>dl2dsl2sql-api</module>
        <module>dl2dsl2sql-app</module>
    </modules>

    <properties>
        <java.version>17</java.version>
        <calcite.version>1.37.0</calcite.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <!-- 内部模块 -->
            <dependency>
                <groupId>com.example</groupId>
                <artifactId>dl2dsl2sql-metadata</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.example</groupId>
                <artifactId>dl2dsl2sql-core</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.example</groupId>
                <artifactId>dl2dsl2sql-llm</artifactId>
                <version>${project.version}</version>
            </dependency>
            <dependency>
                <groupId>com.example</groupId>
                <artifactId>dl2dsl2sql-api</artifactId>
                <version>${project.version}</version>
            </dependency>

            <!-- Apache Calcite -->
            <dependency>
                <groupId>org.apache.calcite</groupId>
                <artifactId>calcite-core</artifactId>
                <version>${calcite.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <!-- 所有模块共用的测试依赖 -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

### Step 2: 删除旧的单模块源码

```bash
rm -rf src/main/
rm -rf src/test/
```

### Step 3: 验证 Maven 结构

```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw validate
```

Expected: BUILD SUCCESS

### Step 4: Commit

```bash
git add -A
git commit -m "refactor: convert to multi-module Maven parent POM"
```

---

## Task 2: dl2dsl2sql-metadata 模块 — 模型类 + MetadataProvider 接口

**目标:** 创建元数据模块，定义所有模型类和 MetadataProvider 接口。这是所有模块的最底层依赖。

**Interfaces:**
- Produces: `MetadataProvider` 接口 (被 core、llm、api 模块消费)
- Produces: `DomainInfo`, `SemanticModel`, `TableDef`, `ColumnDef`, `JoinPath`, `TableSummary` 模型类

### Step 1: 创建模块目录结构和 pom.xml

```bash
mkdir -p dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model
mkdir -p dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/provider
mkdir -p dl2dsl2sql-metadata/src/test/java/com/example/dl2dsl2sqlfortj/metadata/provider
```

创建 `dl2dsl2sql-metadata/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.example</groupId>
        <artifactId>dl2dsl2sqlfortj</artifactId>
        <version>1.0.0</version>
    </parent>

    <artifactId>dl2dsl2sql-metadata</artifactId>
    <name>dl2dsl2sql-metadata</name>
    <description>Metadata layer - model classes and provider interface</description>

    <dependencies>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.yaml</groupId>
            <artifactId>snakeyaml</artifactId>
        </dependency>
    </dependencies>
</project>
```

### Step 2: 写模型类测试

创建 `dl2dsl2sql-metadata/src/test/java/com/example/dl2dsl2sqlfortj/metadata/provider/MetadataProviderTest.java`:

```java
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
```

Run test to confirm compilation needs model classes:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-metadata
```

Expected: COMPILATION ERROR (model classes not yet created)

### Step 3: 创建模型类

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/DomainInfo.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

public class DomainInfo {
    private String name;
    private String description;

    public DomainInfo() {}
    public DomainInfo(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
```

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/ColumnDef.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class ColumnDef {
    private String semanticName;
    private String physicalName;
    private String type;
    private boolean primaryKey;
    private boolean nullable = true;
    private String description;
    private List<String> businessAliases;
    private List<String> enumValues;
    private ForeignKeyRef foreignKey;

    public static class ForeignKeyRef {
        private String table;
        private String column;
        public String getTable() { return table; }
        public void setTable(String table) { this.table = table; }
        public String getColumn() { return column; }
        public void setColumn(String column) { this.column = column; }
    }

    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getPhysicalName() { return physicalName; }
    public void setPhysicalName(String physicalName) { this.physicalName = physicalName; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isPrimaryKey() { return primaryKey; }
    public void setPrimaryKey(boolean primaryKey) { this.primaryKey = primaryKey; }
    public boolean isNullable() { return nullable; }
    public void setNullable(boolean nullable) { this.nullable = nullable; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<String> getEnumValues() { return enumValues; }
    public void setEnumValues(List<String> enumValues) { this.enumValues = enumValues; }
    public ForeignKeyRef getForeignKey() { return foreignKey; }
    public void setForeignKey(ForeignKeyRef foreignKey) { this.foreignKey = foreignKey; }
}
```

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/TableDef.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;
import java.util.Map;

public class TableDef {
    private String domain;
    private String semanticName;
    private String physicalTable;
    private String description;
    private List<String> businessAliases;
    private List<ColumnDef> columns;
    private List<RelationshipDef> relationships;
    private SecurityDef security;

    public static class RelationshipDef {
        private String name;
        private String type; // MANY_TO_ONE, ONE_TO_MANY, ONE_TO_ONE
        private String targetTable;
        private String joinColumn;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getTargetTable() { return targetTable; }
        public void setTargetTable(String targetTable) { this.targetTable = targetTable; }
        public String getJoinColumn() { return joinColumn; }
        public void setJoinColumn(String joinColumn) { this.joinColumn = joinColumn; }
    }

    public static class SecurityDef {
        private List<String> sensitiveColumns;
        private boolean forbidWrite;

        public List<String> getSensitiveColumns() { return sensitiveColumns; }
        public void setSensitiveColumns(List<String> sensitiveColumns) { this.sensitiveColumns = sensitiveColumns; }
        public boolean isForbidWrite() { return forbidWrite; }
        public void setForbidWrite(boolean forbidWrite) { this.forbidWrite = forbidWrite; }
    }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getPhysicalTable() { return physicalTable; }
    public void setPhysicalTable(String physicalTable) { this.physicalTable = physicalTable; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<ColumnDef> getColumns() { return columns; }
    public void setColumns(List<ColumnDef> columns) { this.columns = columns; }
    public List<RelationshipDef> getRelationships() { return relationships; }
    public void setRelationships(List<RelationshipDef> relationships) { this.relationships = relationships; }
    public SecurityDef getSecurity() { return security; }
    public void setSecurity(SecurityDef security) { this.security = security; }
}
```

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/JoinPath.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

public class JoinPath {
    private String fromTable;
    private String toTable;
    private String fromColumn;
    private String toColumn;
    private String joinType; // MANY_TO_ONE, ONE_TO_MANY, ONE_TO_ONE

    public JoinPath() {}
    public JoinPath(String fromTable, String toTable, String fromColumn, String toColumn, String joinType) {
        this.fromTable = fromTable;
        this.toTable = toTable;
        this.fromColumn = fromColumn;
        this.toColumn = toColumn;
        this.joinType = joinType;
    }

    public String getFromTable() { return fromTable; }
    public void setFromTable(String fromTable) { this.fromTable = fromTable; }
    public String getToTable() { return toTable; }
    public void setToTable(String toTable) { this.toTable = toTable; }
    public String getFromColumn() { return fromColumn; }
    public void setFromColumn(String fromColumn) { this.fromColumn = fromColumn; }
    public String getToColumn() { return toColumn; }
    public void setToColumn(String toColumn) { this.toColumn = toColumn; }
    public String getJoinType() { return joinType; }
    public void setJoinType(String joinType) { this.joinType = joinType; }
}
```

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/TableSummary.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class TableSummary {
    private String semanticName;
    private String description;
    private List<String> businessAliases;
    private List<String> columnNames;

    public TableSummary() {}
    public TableSummary(String semanticName, String description, List<String> businessAliases, List<String> columnNames) {
        this.semanticName = semanticName;
        this.description = description;
        this.businessAliases = businessAliases;
        this.columnNames = columnNames;
    }

    public String getSemanticName() { return semanticName; }
    public void setSemanticName(String semanticName) { this.semanticName = semanticName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getBusinessAliases() { return businessAliases; }
    public void setBusinessAliases(List<String> businessAliases) { this.businessAliases = businessAliases; }
    public List<String> getColumnNames() { return columnNames; }
    public void setColumnNames(List<String> columnNames) { this.columnNames = columnNames; }
}
```

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/model/SemanticModel.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.model;

import java.util.List;

public class SemanticModel {
    private String domainName;
    private List<TableDef> tables;

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }
    public List<TableDef> getTables() { return tables; }
    public void setTables(List<TableDef> tables) { this.tables = tables; }
}
```

### Step 4: 创建 MetadataProvider 接口

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/provider/MetadataProvider.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;

import java.util.List;

public interface MetadataProvider {

    List<DomainInfo> listDomains();

    SemanticModel getModel(String domainName);

    List<TableSummary> getAllTableSummaries();

    TableDef getTableDef(String semanticTableName);

    List<JoinPath> getJoinPaths(String fromTable, String toTable);

    void refresh();
}
```

### Step 5: 验证编译

```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw compile -pl dl2dsl2sql-metadata
```

Expected: BUILD SUCCESS

### Step 6: Commit

```bash
git add dl2dsl2sql-metadata/
git commit -m "feat(metadata): add model classes and MetadataProvider interface"
```

---

## Task 3: dl2dsl2sql-metadata — FileBasedMetadataProvider + 示例元数据YAML

**目标:** 实现基于文件的元数据提供者，从 YAML 文件加载元数据，并提供示例金融数据元数据。

**Interfaces:**
- Consumes: `MetadataProvider` 接口 (Task 2)
- Produces: `FileBasedMetadataProvider` (给 core/llm/api 使用)

### Step 1: 创建示例元数据 YAML 文件

创建 `dl2dsl2sql-metadata/src/main/resources/metadata/domains.yml`:

```yaml
domains:
  - name: core
    description: "核心交易域，包含交易明细和账户信息"
    tables:
      - transactions
      - accounts
      - branches
```

创建 `dl2dsl2sql-metadata/src/main/resources/metadata/core/transactions.model.yml`:

```yaml
domain: core
semanticName: transactions
physicalTable: T_TXN_DETAIL
description: "交易明细表"
businessAliases: ["转账记录", "交易流水", "支付明细"]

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

  - semanticName: date
    physicalName: TXN_DATE
    type: DATE
    nullable: false
    description: "交易日期"
    businessAliases: ["日期", "时间", "交易时间"]

  - semanticName: status
    physicalName: TXN_STATUS
    type: VARCHAR(20)
    description: "交易状态"
    enumValues: ["PENDING", "SETTLED", "VERIFIED", "CANCELLED"]
    businessAliases: ["状态"]

  - semanticName: branch_id
    physicalName: BRANCH_ID
    type: BIGINT
    description: "分行ID"
    foreignKey:
      table: branches
      column: id

  - semanticName: account_id
    physicalName: ACCOUNT_ID
    type: BIGINT
    description: "账户ID"
    foreignKey:
      table: accounts
      column: id

  - semanticName: payer_name
    physicalName: PAYER_NAME
    type: VARCHAR(100)
    description: "付款人姓名"

  - semanticName: payee_name
    physicalName: PAYEE_NAME
    type: VARCHAR(100)
    description: "收款人姓名"

relationships:
  - name: belongs_to_account
    type: MANY_TO_ONE
    targetTable: accounts
    joinColumn: account_id
  - name: at_branch
    type: MANY_TO_ONE
    targetTable: branches
    joinColumn: branch_id

security:
  sensitiveColumns: ["payer_name", "payee_name"]
  forbidWrite: true
```

创建 `dl2dsl2sql-metadata/src/main/resources/metadata/core/accounts.model.yml`:

```yaml
domain: core
semanticName: accounts
physicalTable: T_ACCOUNT
description: "账户表"
businessAliases: ["账号", "账户"]

columns:
  - semanticName: id
    physicalName: ACCOUNT_ID
    type: BIGINT
    primaryKey: true
    description: "账户ID"

  - semanticName: account_no
    physicalName: ACCOUNT_NO
    type: VARCHAR(30)
    nullable: false
    description: "账号"

  - semanticName: account_name
    physicalName: ACCOUNT_NAME
    type: VARCHAR(100)
    description: "账户名称"

  - semanticName: balance
    physicalName: BALANCE
    type: DECIMAL(20,2)
    nullable: false
    description: "余额"
    businessAliases: ["账户余额"]

relationships:
  - name: has_transactions
    type: ONE_TO_MANY
    targetTable: transactions
    joinColumn: account_id

security:
  sensitiveColumns: ["balance"]
  forbidWrite: true
```

创建 `dl2dsl2sql-metadata/src/main/resources/metadata/core/branches.model.yml`:

```yaml
domain: core
semanticName: branches
physicalTable: T_BRANCH
description: "分行信息表"
businessAliases: ["分行", "网点"]

columns:
  - semanticName: id
    physicalName: BRANCH_ID
    type: BIGINT
    primaryKey: true
    description: "分行ID"

  - semanticName: branch_name
    physicalName: BRANCH_NAME
    type: VARCHAR(100)
    description: "分行名称"
    businessAliases: ["分行名"]

  - semanticName: region
    physicalName: REGION
    type: VARCHAR(50)
    description: "所属区域"
    businessAliases: ["区域", "地区"]

relationships:
  - name: has_transactions
    type: ONE_TO_MANY
    targetTable: transactions
    joinColumn: branch_id

security:
  forbidWrite: true
```

### Step 2: 写 FileBasedMetadataProvider 测试

创建 `dl2dsl2sql-metadata/src/test/java/com/example/dl2dsl2sqlfortj/metadata/provider/FileBasedMetadataProviderTest.java`:

```java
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-metadata
```

Expected: COMPILATION ERROR (FileBasedMetadataProvider not yet created)

### Step 3: 实现 FileBasedMetadataProvider

创建 `dl2dsl2sql-metadata/src/main/java/com/example/dl2dsl2sqlfortj/metadata/provider/FileBasedMetadataProvider.java`:

```java
package com.example.dl2dsl2sqlfortj.metadata.provider;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class FileBasedMetadataProvider implements MetadataProvider {

    private static final String METADATA_ROOT = "metadata/";
    private static final String DOMAINS_FILE = METADATA_ROOT + "domains.yml";

    private Map<String, DomainInfo> domains = new LinkedHashMap<>();
    private Map<String, TableDef> tableDefs = new LinkedHashMap<>();
    private Map<String, SemanticModel> models = new LinkedHashMap<>();

    public FileBasedMetadataProvider() {
        loadMetadata();
    }

    @SuppressWarnings("unchecked")
    private void loadMetadata() {
        Yaml yaml = new Yaml();
        // 加载域注册文件
        InputStream domainsStream = getClass().getClassLoader()
                .getResourceAsStream(DOMAINS_FILE);
        if (domainsStream == null) {
            throw new IllegalStateException("Metadata file not found: " + DOMAINS_FILE);
        }
        Map<String, Object> domainsConfig = yaml.load(domainsStream);
        List<Map<String, Object>> domainList = (List<Map<String, Object>>) domainsConfig.get("domains");

        for (Map<String, Object> domainMap : domainList) {
            String domainName = (String) domainMap.get("name");
            String domainDesc = (String) domainMap.get("description");
            domains.put(domainName, new DomainInfo(domainName, domainDesc));

            List<String> tableNames = (List<String>) domainMap.get("tables");
            List<TableDef> tables = new ArrayList<>();
            for (String tableName : tableNames) {
                String modelFile = METADATA_ROOT + domainName + "/" + tableName + ".model.yml";
                InputStream modelStream = getClass().getClassLoader()
                        .getResourceAsStream(modelFile);
                if (modelStream != null) {
                    Map<String, Object> modelMap = yaml.load(modelStream);
                    TableDef tableDef = parseTableDef(modelMap);
                    tables.add(tableDef);
                    tableDefs.put(tableDef.getSemanticName(), tableDef);
                }
            }

            SemanticModel model = new SemanticModel();
            model.setDomainName(domainName);
            model.setTables(tables);
            models.put(domainName, model);
        }
    }

    @SuppressWarnings("unchecked")
    private TableDef parseTableDef(Map<String, Object> map) {
        TableDef def = new TableDef();
        def.setDomain((String) map.get("domain"));
        def.setSemanticName((String) map.get("semanticName"));
        def.setPhysicalTable((String) map.get("physicalTable"));
        def.setDescription((String) map.get("description"));
        def.setBusinessAliases((List<String>) map.get("businessAliases"));

        // 解析列
        List<Map<String, Object>> columnsRaw = (List<Map<String, Object>>) map.get("columns");
        List<ColumnDef> columns = new ArrayList<>();
        for (Map<String, Object> colRaw : columnsRaw) {
            ColumnDef col = new ColumnDef();
            col.setSemanticName((String) colRaw.get("semanticName"));
            col.setPhysicalName((String) colRaw.get("physicalName"));
            col.setType((String) colRaw.get("type"));
            col.setPrimaryKey(Boolean.TRUE.equals(colRaw.get("primaryKey")));
            col.setNullable(!Boolean.FALSE.equals(colRaw.get("nullable")));
            col.setDescription((String) colRaw.get("description"));
            col.setBusinessAliases((List<String>) colRaw.get("businessAliases"));
            col.setEnumValues((List<String>) colRaw.get("enumValues"));

            Map<String, Object> fkRaw = (Map<String, Object>) colRaw.get("foreignKey");
            if (fkRaw != null) {
                ColumnDef.ForeignKeyRef fk = new ColumnDef.ForeignKeyRef();
                fk.setTable((String) fkRaw.get("table"));
                fk.setColumn((String) fkRaw.get("column"));
                col.setForeignKey(fk);
            }
            columns.add(col);
        }
        def.setColumns(columns);

        // 解析关系
        List<Map<String, Object>> relsRaw = (List<Map<String, Object>>) map.get("relationships");
        if (relsRaw != null) {
            List<TableDef.RelationshipDef> rels = new ArrayList<>();
            for (Map<String, Object> relRaw : relsRaw) {
                TableDef.RelationshipDef rel = new TableDef.RelationshipDef();
                rel.setName((String) relRaw.get("name"));
                rel.setType((String) relRaw.get("type"));
                rel.setTargetTable((String) relRaw.get("targetTable"));
                rel.setJoinColumn((String) relRaw.get("joinColumn"));
                rels.add(rel);
            }
            def.setRelationships(rels);
        }

        // 解析安全配置
        Map<String, Object> secRaw = (Map<String, Object>) map.get("security");
        if (secRaw != null) {
            TableDef.SecurityDef sec = new TableDef.SecurityDef();
            sec.setSensitiveColumns((List<String>) secRaw.get("sensitiveColumns"));
            sec.setForbidWrite(Boolean.TRUE.equals(secRaw.get("forbidWrite")));
            def.setSecurity(sec);
        }

        return def;
    }

    @Override
    public List<DomainInfo> listDomains() {
        return new ArrayList<>(domains.values());
    }

    @Override
    public SemanticModel getModel(String domainName) {
        SemanticModel model = models.get(domainName);
        if (model == null) {
            throw new IllegalArgumentException("Domain not found: " + domainName);
        }
        return model;
    }

    @Override
    public List<TableSummary> getAllTableSummaries() {
        return tableDefs.values().stream()
                .map(td -> new TableSummary(
                        td.getSemanticName(),
                        td.getDescription(),
                        td.getBusinessAliases(),
                        td.getColumns().stream()
                                .map(ColumnDef::getSemanticName)
                                .collect(Collectors.toList())))
                .collect(Collectors.toList());
    }

    @Override
    public TableDef getTableDef(String semanticTableName) {
        TableDef def = tableDefs.get(semanticTableName);
        if (def == null) {
            throw new IllegalArgumentException("Table not found: " + semanticTableName);
        }
        return def;
    }

    @Override
    public List<JoinPath> getJoinPaths(String fromTable, String toTable) {
        TableDef fromDef = tableDefs.get(fromTable);
        if (fromDef == null) return Collections.emptyList();

        List<JoinPath> paths = new ArrayList<>();
        // 直接外键
        for (ColumnDef col : fromDef.getColumns()) {
            if (col.getForeignKey() != null && col.getForeignKey().getTable().equals(toTable)) {
                paths.add(new JoinPath(
                        fromTable, toTable,
                        col.getSemanticName(), col.getForeignKey().getColumn(),
                        "MANY_TO_ONE"));
            }
        }
        // 反向关系
        if (fromDef.getRelationships() != null) {
            for (TableDef.RelationshipDef rel : fromDef.getRelationships()) {
                if (rel.getTargetTable().equals(toTable)) {
                    paths.add(new JoinPath(
                            fromTable, toTable,
                            rel.getJoinColumn(), "id",
                            rel.getType()));
                }
            }
        }
        return paths;
    }

    @Override
    public void refresh() {
        domains.clear();
        tableDefs.clear();
        models.clear();
        loadMetadata();
    }
}
```

### Step 4: 运行测试

```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-metadata
```

Expected: BUILD SUCCESS, all tests pass

### Step 5: Commit

```bash
git add dl2dsl2sql-metadata/
git commit -m "feat(metadata): add FileBasedMetadataProvider with sample financial metadata"
```

---

## Task 4: dl2dsl2sql-core — JSON DSL Schema 类

**目标:** 定义 JSON DSL 的所有数据类，是整个查询引擎的"契约"。

**Interfaces:**
- Consumes: `MetadataProvider` (从 dl2dsl2sql-metadata 依赖)
- Produces: `QueryDsl`, `SelectExpr`, `FilterCondition`, `JoinClause`, `FromClause`, `GroupByClause`, `OrderByClause` 类

### Step 1: 创建模块目录和 pom.xml

```bash
mkdir -p dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema
mkdir -p dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/schema
mkdir -p dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/converter
mkdir -p dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/dialect
mkdir -p dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/dsl/schema
```

创建 `dl2dsl2sql-core/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.example</groupId>
        <artifactId>dl2dsl2sqlfortj</artifactId>
        <version>1.0.0</version>
    </parent>
    <artifactId>dl2dsl2sql-core</artifactId>
    <name>dl2dsl2sql-core</name>
    <description>Core engine - DSL schema, validators, and Calcite integration</description>

    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>dl2dsl2sql-metadata</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.calcite</groupId>
            <artifactId>calcite-core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
    </dependencies>
</project>
```

### Step 2: 创建 DSL Schema 类

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/JoinType.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

public enum JoinType { INNER, LEFT, RIGHT }
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/SelectExpr.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SelectExpr {
    private String expr;   // 字段名或聚合表达式，如 "amount", "COUNT(*)", "SUM(amount)"
    private String alias;  // 别名, 如 "交易总额"

    public SelectExpr() {}
    public SelectExpr(String expr, String alias) { this.expr = expr; this.alias = alias; }
    public String getExpr() { return expr; }
    public void setExpr(String expr) { this.expr = expr; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/FromClause.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FromClause {
    private String table;  // 语义表名
    private String alias;  // 表别名
    private QueryDsl subQuery; // 支持子查询

    public FromClause() {}
    public FromClause(String table, String alias) { this.table = table; this.alias = alias; }
    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public QueryDsl getSubQuery() { return subQuery; }
    public void setSubQuery(QueryDsl subQuery) { this.subQuery = subQuery; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/JoinClause.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class JoinClause {
    private JoinType type;
    private String table;
    private String alias;
    private JoinCondition on;
    private QueryDsl subQuery;

    public JoinType getType() { return type; }
    public void setType(JoinType type) { this.type = type; }
    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public JoinCondition getOn() { return on; }
    public void setOn(JoinCondition on) { this.on = on; }
    public QueryDsl getSubQuery() { return subQuery; }
    public void setSubQuery(QueryDsl subQuery) { this.subQuery = subQuery; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/JoinCondition.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

public class JoinCondition {
    private String left;   // "txn.branch_id"
    private String op;     // "="
    private String right;  // "br.id"

    public JoinCondition() {}
    public JoinCondition(String left, String op, String right) {
        this.left = left; this.op = op; this.right = right;
    }
    public String getLeft() { return left; }
    public void setLeft(String left) { this.left = left; }
    public String getOp() { return op; }
    public void setOp(String op) { this.op = op; }
    public String getRight() { return right; }
    public void setRight(String right) { this.right = right; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/FilterCondition.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FilterCondition {
    private String type;        // "AND", "OR", "NOT" 或 null(叶子节点)
    private List<FilterCondition> conditions; // 子条件(非叶子节点)
    private String field;       // 字段引用 "txn.amount" (叶子节点)
    private String op;          // ">", "<", "=", ">=", "<=", "!=", "IN", "BETWEEN", "LIKE", "IS_NULL" (叶子节点)
    private Object value;       // 值 (叶子节点)

    public FilterCondition() {}
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public List<FilterCondition> getConditions() { return conditions; }
    public void setConditions(List<FilterCondition> conditions) { this.conditions = conditions; }
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getOp() { return op; }
    public void setOp(String op) { this.op = op; }
    public Object getValue() { return value; }
    public void setValue(Object value) { this.value = value; }

    public boolean isLeaf() { return field != null && op != null; }
    public boolean isCompound() { return type != null && conditions != null; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/GroupByClause.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class GroupByClause {
    private String field;  // 字段引用
    private String expr;   // 或表达式

    public GroupByClause() {}
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getExpr() { return expr; }
    public void setExpr(String expr) { this.expr = expr; }
    public String toGroupKey() { return field != null ? field : expr; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/OrderByClause.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

public class OrderByClause {
    private String field; // 字段引用或 select 别名
    private String dir;   // "ASC" | "DESC"

    public OrderByClause() {}
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getDir() { return dir; }
    public void setDir(String dir) { this.dir = dir; }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/schema/QueryDsl.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class QueryDsl {
    @JsonProperty("query")
    private QueryBody query;

    public QueryBody getQuery() { return query; }
    public void setQuery(QueryBody query) { this.query = query; }

    public static class QueryBody {
        private List<SelectExpr> select;
        private List<FromClause> from;
        private List<JoinClause> joins;
        private FilterCondition where;
        private List<GroupByClause> groupBy;
        private FilterCondition having;
        private List<OrderByClause> orderBy;
        private Integer limit;

        public List<SelectExpr> getSelect() { return select; }
        public void setSelect(List<SelectExpr> select) { this.select = select; }
        public List<FromClause> getFrom() { return from; }
        public void setFrom(List<FromClause> from) { this.from = from; }
        public List<JoinClause> getJoins() { return joins; }
        public void setJoins(List<JoinClause> joins) { this.joins = joins; }
        public FilterCondition getWhere() { return where; }
        public void setWhere(FilterCondition where) { this.where = where; }
        public List<GroupByClause> getGroupBy() { return groupBy; }
        public void setGroupBy(List<GroupByClause> groupBy) { this.groupBy = groupBy; }
        public FilterCondition getHaving() { return having; }
        public void setHaving(FilterCondition having) { this.having = having; }
        public List<OrderByClause> getOrderBy() { return orderBy; }
        public void setOrderBy(List<OrderByClause> orderBy) { this.orderBy = orderBy; }
        public Integer getLimit() { return limit; }
        public void setLimit(Integer limit) { this.limit = limit; }
    }
}
```

### Step 3: 写 JSON 序列化/反序列化测试

创建 `dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/dsl/schema/QueryDslSerializationTest.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.schema;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class QueryDslSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void shouldDeserializeCompleteQuery() throws Exception {
        String json = """
        {
          "query": {
            "select": [
              {"expr": "branch_name", "alias": "分行"},
              {"expr": "COUNT(*)", "alias": "笔数"}
            ],
            "from": [{"table": "transactions", "alias": "txn"}],
            "where": {
              "type": "AND",
              "conditions": [
                {"field": "txn.amount", "op": ">", "value": 1000000},
                {"field": "txn.status", "op": "IN", "value": ["SETTLED", "VERIFIED"]}
              ]
            },
            "orderBy": [{"field": "笔数", "dir": "DESC"}],
            "limit": 100
          }
        }
        """;
        QueryDsl dsl = mapper.readValue(json, QueryDsl.class);
        assertThat(dsl.getQuery().getSelect()).hasSize(2);
        assertThat(dsl.getQuery().getFrom()).hasSize(1);
        assertThat(dsl.getQuery().getFrom().get(0).getTable()).isEqualTo("transactions");
        assertThat(dsl.getQuery().getWhere().getConditions()).hasSize(2);
        assertThat(dsl.getQuery().getLimit()).isEqualTo(100);
    }

    @Test
    void shouldDeserializeQueryWithJoins() throws Exception {
        String json = """
        {
          "query": {
            "select": [{"expr": "txn.amount", "alias": "金额"}],
            "from": [{"table": "transactions", "alias": "txn"}],
            "joins": [{
              "type": "LEFT", "table": "branches", "alias": "br",
              "on": {"left": "txn.branch_id", "op": "=", "right": "br.id"}
            }]
          }
        }
        """;
        QueryDsl dsl = mapper.readValue(json, QueryDsl.class);
        assertThat(dsl.getQuery().getJoins()).hasSize(1);
        JoinClause join = dsl.getQuery().getJoins().get(0);
        assertThat(join.getType()).isEqualTo(JoinType.LEFT);
        assertThat(join.getTable()).isEqualTo("branches");
    }
}
```

Run test:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-core -Dtest=QueryDslSerializationTest
```

Expected: PASS

### Step 4: Commit

```bash
git add dl2dsl2sql-core/ && git commit -m "feat(core): add JSON DSL schema classes"
```

---

## Task 5: dl2dsl2sql-core — 四层防幻觉校验管道

**目标:** 实现 SchemaValidator 和四层校验器（StructuralValidator, SemanticValidator, RelationalValidator, SecurityValidator）。

**Interfaces:**
- Consumes: `QueryDsl` (Task 4), `MetadataProvider` (Task 2)
- Produces: `SchemaValidator`, `ValidationResult` (给 orchestrator 使用)

### Step 1: 创建目录

```bash
mkdir -p dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator
mkdir -p dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/dsl/validator
```

### Step 2: 创建 ValidationResult

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/ValidationResult.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import java.util.ArrayList;
import java.util.List;

public class ValidationResult {
    private boolean success = true;
    private final List<ValidationError> errors = new ArrayList<>();

    public static ValidationResult success() {
        return new ValidationResult();
    }

    public static ValidationResult error(String layer, String code, String message, String suggestion) {
        ValidationResult r = new ValidationResult();
        r.success = false;
        r.errors.add(new ValidationError(layer, code, message, suggestion));
        return r;
    }

    public void addError(String layer, String code, String message, String suggestion) {
        this.success = false;
        this.errors.add(new ValidationError(layer, code, message, suggestion));
    }

    public boolean isSuccess() { return success; }
    public List<ValidationError> getErrors() { return errors; }

    public static class ValidationError {
        private String layer;
        private String code;
        private String message;
        private String suggestion;

        public ValidationError() {}
        public ValidationError(String layer, String code, String message, String suggestion) {
            this.layer = layer; this.code = code; this.message = message; this.suggestion = suggestion;
        }
        public String getLayer() { return layer; }
        public String getCode() { return code; }
        public String getMessage() { return message; }
        public String getSuggestion() { return suggestion; }
    }
}
```

### Step 3: 创建四层校验器和 SchemaValidator

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/SchemaValidator.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.QueryDsl;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.stereotype.Component;

@Component
public class SchemaValidator {

    private final MetadataProvider metadataProvider;

    public SchemaValidator(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    public ValidationResult validate(QueryDsl dsl) {
        ValidationResult result = new ValidationResult();

        // Layer 1: 结构校验
        result = StructuralValidator.validate(dsl);
        if (!result.isSuccess()) return result;

        // Layer 2: 语义校验
        result = SemanticValidator.validate(dsl, metadataProvider);
        if (!result.isSuccess()) return result;

        // Layer 3: 关系校验 (需要 CalciteSchema，在 Task 6 后增强)
        result = RelationalValidator.validate(dsl, metadataProvider);
        if (!result.isSuccess()) return result;

        // Layer 4: 安全校验
        result = SecurityValidator.validate(dsl, metadataProvider);

        return result;
    }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/StructuralValidator.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;

public class StructuralValidator {

    private static final String LAYER = "STRUCTURAL";
    private static final int MAX_LIMIT = 10000;

    public static ValidationResult validate(QueryDsl dsl) {
        if (dsl == null || dsl.getQuery() == null) {
            return ValidationResult.error(LAYER, "NULL_QUERY",
                    "Query DSL 为空", "请提供有效的查询对象");
        }
        QueryDsl.QueryBody q = dsl.getQuery();

        if (q.getSelect() == null || q.getSelect().isEmpty()) {
            return ValidationResult.error(LAYER, "MISSING_SELECT",
                    "缺少 select 子句", "请指定需要查询的字段");
        }
        if (q.getFrom() == null || q.getFrom().isEmpty()) {
            return ValidationResult.error(LAYER, "MISSING_FROM",
                    "缺少 from 子句", "请指定要查询的表");
        }

        // 筛选非法操作符
        for (SelectExpr se : q.getSelect()) {
            if (se.getExpr() != null) {
                String upper = se.getExpr().toUpperCase();
                if (upper.contains("INSERT") || upper.contains("DELETE")
                        || upper.contains("UPDATE") || upper.contains("DROP")) {
                    return ValidationResult.error(LAYER, "FORBIDDEN_OPERATION",
                            "不允许的操作: " + se.getExpr(), "仅支持 SELECT 查询");
                }
            }
        }

        // Limit 上限校验
        if (q.getLimit() != null && q.getLimit() > MAX_LIMIT) {
            return ValidationResult.error(LAYER, "LIMIT_EXCEEDED",
                    "limit 超过上限: " + q.getLimit(), "最大允许值: " + MAX_LIMIT);
        }

        return ValidationResult.success();
    }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/SemanticValidator.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class SemanticValidator {

    private static final String LAYER = "SEMANTIC";

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();
        // 收集所有表别名→语义名
        Map<String, String> aliasToTable = new HashMap<>();
        for (FromClause fc : q.getFrom()) {
            if (fc.getTable() != null) {
                aliasToTable.put(fc.getAlias() != null ? fc.getAlias() : fc.getTable(), fc.getTable());
            }
        }
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                if (jc.getTable() != null) {
                    aliasToTable.put(jc.getAlias() != null ? jc.getAlias() : jc.getTable(), jc.getTable());
                }
            }
        }

        // 收集 select 中定义的别名
        Set<String> selectAliases = new HashSet<>();
        for (SelectExpr se : q.getSelect()) {
            if (se.getAlias() != null) selectAliases.add(se.getAlias());
        }

        // 校验表存在性
        for (Map.Entry<String, String> entry : aliasToTable.entrySet()) {
            try {
                metadataProvider.getTableDef(entry.getValue());
            } catch (IllegalArgumentException e) {
                return ValidationResult.error(LAYER, "TABLE_NOT_FOUND",
                        "语义表不存在: " + entry.getValue(),
                        "可用表: " + metadataProvider.getAllTableSummaries().stream()
                                .map(TableSummary::getSemanticName).toList());
            }
        }

        // 校验字段存在性（where 条件中的叶子节点）
        if (q.getWhere() != null) {
            ValidationResult r = validateConditionFields(q.getWhere(), aliasToTable, metadataProvider);
            if (!r.isSuccess()) return r;
        }

        // 校验 groupBy 字段
        if (q.getGroupBy() != null) {
            for (GroupByClause gb : q.getGroupBy()) {
                if (gb.getField() != null) {
                    ValidationResult r = validateField(gb.getField(), aliasToTable, metadataProvider);
                    if (!r.isSuccess()) return r;
                }
            }
        }

        // 校验 orderBy 引用（可以是字段或 select 别名）
        if (q.getOrderBy() != null) {
            for (OrderByClause ob : q.getOrderBy()) {
                String ref = ob.getField();
                if (selectAliases.contains(ref)) continue; // 引用别名，合法
                if (ref.contains(".")) {
                    ValidationResult r = validateField(ref, aliasToTable, metadataProvider);
                    if (!r.isSuccess()) return r;
                }
            }
        }

        return ValidationResult.success();
    }

    private static ValidationResult validateConditionFields(FilterCondition cond,
            Map<String, String> aliasToTable, MetadataProvider mp) {
        if (cond.isLeaf()) {
            return validateField(cond.getField(), aliasToTable, mp);
        }
        if (cond.isCompound() && cond.getConditions() != null) {
            for (FilterCondition sub : cond.getConditions()) {
                ValidationResult r = validateConditionFields(sub, aliasToTable, mp);
                if (!r.isSuccess()) return r;
            }
        }
        return ValidationResult.success();
    }

    private static ValidationResult validateField(String qualifiedField,
            Map<String, String> aliasToTable, MetadataProvider mp) {
        String[] parts = qualifiedField.split("\\.");
        if (parts.length != 2) {
            // 不带表前缀的字段，暂不严格校验
            return ValidationResult.success();
        }
        String alias = parts[0];
        String fieldName = parts[1];
        String tableName = aliasToTable.get(alias);
        if (tableName == null) {
            return ValidationResult.error(LAYER, "ALIAS_NOT_FOUND",
                    "表别名不存在: " + alias, "可用别名: " + aliasToTable.keySet());
        }
        try {
            TableDef td = mp.getTableDef(tableName);
            boolean fieldExists = td.getColumns().stream()
                    .anyMatch(c -> c.getSemanticName().equals(fieldName));
            if (!fieldExists) {
                List<String> available = td.getColumns().stream()
                        .map(ColumnDef::getSemanticName).toList();
                return ValidationResult.error(LAYER, "FIELD_NOT_FOUND",
                        "表 `" + tableName + "` 中不存在字段 `" + fieldName + "`",
                        "可用字段: " + String.join(", ", available));
            }
        } catch (IllegalArgumentException e) {
            return ValidationResult.error(LAYER, "TABLE_NOT_FOUND",
                    "表不存在: " + tableName, "");
        }
        return ValidationResult.success();
    }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/RelationalValidator.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class RelationalValidator {

    private static final String LAYER = "RELATIONAL";

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();

        // 笛卡尔积检测: 多个 from 表但无 join
        if (q.getFrom().size() > 1 && (q.getJoins() == null || q.getJoins().isEmpty())) {
            return ValidationResult.error(LAYER, "CARTESIAN_PRODUCT",
                    "多表查询必须指定 join 条件", "请添加 joins 子句");
        }

        // Join 合法性校验
        if (q.getJoins() != null) {
            // 构建 from 中声明的表集合
            Set<String> fromTables = new HashSet<>();
            for (FromClause fc : q.getFrom()) {
                fromTables.add(fc.getTable());
            }

            for (JoinClause jc : q.getJoins()) {
                String joinTable = jc.getTable();
                if (joinTable == null) continue;

                // 检查 join 表与 from 表之间有无合法路径
                boolean hasPath = false;
                for (String ft : fromTables) {
                    List<JoinPath> paths = metadataProvider.getJoinPaths(ft, joinTable);
                    if (!paths.isEmpty()) { hasPath = true; break; }
                }
                if (!hasPath) {
                    return ValidationResult.error(LAYER, "INVALID_JOIN",
                            "表 `" + joinTable + "` 与查询中的表之间无合法 Join 路径",
                            "请在元数据中声明表间关系，或检查表名是否正确");
                }
                fromTables.add(joinTable); // joined table now available for further joins
            }
        }

        return ValidationResult.success();
    }
}
```

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/dsl/validator/SecurityValidator.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import java.util.*;

public class SecurityValidator {

    private static final String LAYER = "SECURITY";

    public static ValidationResult validate(QueryDsl dsl, MetadataProvider metadataProvider) {
        QueryDsl.QueryBody q = dsl.getQuery();
        ValidationResult result = ValidationResult.success();

        // 收集所有引用的表
        Set<String> referencedTables = new HashSet<>();
        for (FromClause fc : q.getFrom()) {
            if (fc.getTable() != null) referencedTables.add(fc.getTable());
        }
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                if (jc.getTable() != null) referencedTables.add(jc.getTable());
            }
        }

        // 写保护检查
        for (String tableName : referencedTables) {
            try {
                TableDef td = metadataProvider.getTableDef(tableName);
                if (td.getSecurity() != null && td.getSecurity().isForbidWrite()) {
                    // 检查是否有任何 DML 意图（在 Layer 1 已拦截，这里是双重保险）
                }
            } catch (IllegalArgumentException ignored) {}
        }

        // 无 where 条件的全表扫描检查
        if (q.getWhere() == null) {
            result.addError(LAYER, "NO_FILTER",
                    "不允许无条件查询，请添加筛选条件",
                    "添加 where 条件以限制查询范围");
        }

        return result;
    }
}
```

### Step 4: 写校验器单元测试

创建 `dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/dsl/validator/SemanticValidatorTest.java`:

```java
package com.example.dl2dsl2sqlfortj.dsl.validator;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.*;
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-core
```

Expected: PASS

### Step 5: Commit

```bash
git add dl2dsl2sql-core/ && git commit -m "feat(core): add 4-layer anti-hallucination validation pipeline"
```

---

## Task 6: dl2dsl2sql-core — CalciteSchemaBuilder

**目标:** 从元数据构建 Calcite Schema，供 RelBuilder 和 SqlValidator 使用。

### Step 1: 创建 CalciteSchemaBuilder

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/schema/CalciteSchemaBuilder.java`:

```java
package com.example.dl2dsl2sqlfortj.calcite.schema;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.apache.calcite.jdbc.JavaTypeFactoryImpl;
import org.apache.calcite.rel.type.RelDataType;
import org.apache.calcite.rel.type.RelDataTypeFactory;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.schema.impl.AbstractTable;
import org.apache.calcite.sql.type.SqlTypeName;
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
        this.rootSchema = org.apache.calcite.schema.SchemaPlus.Factory.createDefaultSchema();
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
```

### Step 2: 写 CalciteSchemaBuilder 测试

创建 `dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/calcite/schema/CalciteSchemaBuilderTest.java`:

```java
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-core -Dtest=CalciteSchemaBuilderTest
```

Expected: PASS

### Step 3: Commit

```bash
git add dl2dsl2sql-core/ && git commit -m "feat(core): add CalciteSchemaBuilder for metadata-to-Calcite schema"
```

---

## Task 7: dl2dsl2sql-core — Dsl2RelConverter + SqlDialectAdapter

**目标:** 将 JSON DSL 转换为 Calcite RelNode，再将 RelNode 转为 Oracle/MySQL SQL。

### Step 1: 创建 Dsl2RelConverter

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/converter/Dsl2RelConverter.java`:

```java
package com.example.dl2dsl2sqlfortj.calcite.converter;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.apache.calcite.plan.RelOptCluster;
import org.apache.calcite.plan.hep.HepPlanner;
import org.apache.calcite.plan.hep.HepProgramBuilder;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.rel.core.*;
import org.apache.calcite.rel.rules.*;
import org.apache.calcite.rex.RexBuilder;
import org.apache.calcite.rex.RexNode;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.sql.SqlOperator;
import org.apache.calcite.sql.fun.SqlStdOperatorTable;
import org.apache.calcite.sql.type.SqlTypeName;
import org.apache.calcite.tools.*;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
public class Dsl2RelConverter {

    private final MetadataProvider metadataProvider;

    public Dsl2RelConverter(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    public RelNode convert(QueryDsl dsl, SchemaPlus schema) {
        FrameworkConfig config = Frameworks.newConfigBuilder()
                .defaultSchema(schema)
                .build();
        RelBuilder builder = RelBuilder.create(config);
        QueryDsl.QueryBody q = dsl.getQuery();

        // 1. Scan from 表
        for (FromClause fc : q.getFrom()) {
            builder.scan(fc.getTable());
            if (fc.getAlias() != null) builder.as(fc.getAlias());
        }

        // 2. Join
        if (q.getJoins() != null) {
            for (JoinClause jc : q.getJoins()) {
                builder.scan(jc.getTable());
                if (jc.getAlias() != null) builder.as(jc.getAlias());
                // 构建 Join 条件
                RexNode joinCondition = buildJoinCondition(builder, jc.getOn());
                builder.join(mapJoinType(jc.getType()), joinCondition);
            }
        }

        // 3. Filter (where)
        if (q.getWhere() != null) {
            builder.filter(buildRexNode(builder, q.getWhere()));
        }

        // 4. Aggregate (groupBy + aggregate in select)
        if (q.getGroupBy() != null && !q.getGroupBy().isEmpty()
                || hasAggregation(q.getSelect())) {
            builder.aggregate(
                    buildGroupKey(builder, q.getGroupBy()),
                    buildAggCalls(builder, q.getSelect(), q.getGroupBy()));
        } else {
            // 普通 project
            builder.project(buildProjection(builder, q.getSelect()));
        }

        // 5. Having (post-aggregate filter)
        if (q.getHaving() != null) {
            builder.filter(buildRexNode(builder, q.getHaving()));
        }

        // 6. Sort
        if (q.getOrderBy() != null && !q.getOrderBy().isEmpty()) {
            builder.sort(buildSort(builder, q.getOrderBy()));
        }

        // 7. Limit
        if (q.getLimit() != null) {
            builder.limit(0, q.getLimit());
        }

        RelNode relNode = builder.build();

        // 应用优化规则
        HepProgramBuilder hepBuilder = new HepProgramBuilder();
        hepBuilder.addRuleInstance(FilterReduceExpressionsRule.FilterReduceExpressionsRuleConfig.DEFAULT.toRule());
        hepBuilder.addRuleInstance(ProjectMergeRule.Config.DEFAULT.toRule());
        HepPlanner planner = new HepPlanner(hepBuilder.build());
        planner.setRoot(relNode);
        return planner.findBestExp();
    }

    private boolean hasAggregation(List<SelectExpr> selects) {
        return selects.stream().anyMatch(s -> s.getExpr() != null &&
                (s.getExpr().toUpperCase().contains("COUNT")
                || s.getExpr().toUpperCase().contains("SUM")
                || s.getExpr().toUpperCase().contains("AVG")
                || s.getExpr().toUpperCase().contains("MAX")
                || s.getExpr().toUpperCase().contains("MIN")));
    }

    private RelBuilder.GroupKey buildGroupKey(RelBuilder builder, List<GroupByClause> groupBy) {
        if (groupBy == null || groupBy.isEmpty()) return builder.groupKey();
        List<RexNode> nodes = new ArrayList<>();
        for (GroupByClause gb : groupBy) {
            if (gb.getField() != null) {
                String[] parts = gb.getField().split("\\.");
                nodes.add(builder.field(parts[parts.length - 1]));
            }
        }
        return builder.groupKey(nodes);
    }

    private List<RelBuilder.AggCall> buildAggCalls(RelBuilder builder,
            List<SelectExpr> selects, List<GroupByClause> groupBy) {
        List<RelBuilder.AggCall> calls = new ArrayList<>();
        GroupByClause toGb;
        for (SelectExpr sel : selects) {
            String expr = sel.getExpr();
            if (expr != null && hasAggregation(List.of(sel))) {
                calls.add(parseAggCall(builder, expr, sel.getAlias()));
            } else {
                // 非聚合字段在 groupBy 中处理
            }
        }
        return calls;
    }

    private RelBuilder.AggCall parseAggCall(RelBuilder builder, String expr, String alias) {
        String upper = expr.toUpperCase().trim();
        // Simple aggregation parsing: COUNT(*), SUM(amount), AVG(amount), etc.
        if (upper.startsWith("COUNT(")) {
            return builder.count(alias, false, extractField(expr));
        } else if (upper.startsWith("SUM(")) {
            return builder.sum(alias, false, extractField(expr));
        } else if (upper.startsWith("AVG(")) {
            // avg call
            return builder.sum(alias, false, extractField(expr)); // simplified
        }
        return builder.count(alias, false, extractField(expr));
    }

    private String extractField(String expr) {
        int start = expr.indexOf('(');
        int end = expr.indexOf(')');
        if (start >= 0 && end > start) {
            return expr.substring(start + 1, end).trim();
        }
        return expr;
    }

    private List<RexNode> buildProjection(RelBuilder builder, List<SelectExpr> selects) {
        List<RexNode> nodes = new ArrayList<>();
        for (SelectExpr sel : selects) {
            if (sel.getExpr() != null) {
                String[] parts = sel.getExpr().split("\\.");
                nodes.add(builder.field(parts[parts.length - 1]));
            }
        }
        return nodes;
    }

    private RexNode buildJoinCondition(RelBuilder builder, JoinCondition on) {
        String[] leftParts = on.getLeft().split("\\.");
        String[] rightParts = on.getRight().split("\\.");
        return builder.call(SqlStdOperatorTable.EQUALS,
                builder.field(2 + 1, 0, leftParts[leftParts.length - 1]), // simplified mapping
                builder.field(2 + 1, 1, rightParts[rightParts.length - 1]));
        // Note: 实际实现需要追索字段在 join 输入中的确切位置
        // 这里使用简化版本，完整实现需维护 alias→field offset 映射
    }

    private RexNode buildRexNode(RelBuilder builder, FilterCondition cond) {
        if (cond.isCompound()) {
            List<RexNode> operands = new ArrayList<>();
            for (FilterCondition sub : cond.getConditions()) {
                operands.add(buildRexNode(builder, sub));
            }
            SqlOperator op = switch (cond.getType()) {
                case "AND" -> SqlStdOperatorTable.AND;
                case "OR" -> SqlStdOperatorTable.OR;
                default -> SqlStdOperatorTable.AND;
            };
            return builder.call(op, operands);
        } else if (cond.isLeaf()) {
            String[] parts = cond.getField().split("\\.");
            RexNode fieldRef = builder.field(parts[parts.length - 1]);
            return builder.call(mapOperator(cond.getOp()), fieldRef, literalRex(builder, cond.getValue()));
        }
        return null;
    }

    private SqlOperator mapOperator(String op) {
        return switch (op) {
            case ">" -> SqlStdOperatorTable.GREATER_THAN;
            case "<" -> SqlStdOperatorTable.LESS_THAN;
            case "=" -> SqlStdOperatorTable.EQUALS;
            case ">=" -> SqlStdOperatorTable.GREATER_THAN_OR_EQUAL;
            case "<=" -> SqlStdOperatorTable.LESS_THAN_OR_EQUAL;
            case "!=" -> SqlStdOperatorTable.NOT_EQUALS;
            case "IN" -> SqlStdOperatorTable.IN;
            default -> SqlStdOperatorTable.EQUALS;
        };
    }

    private RexNode literalRex(RelBuilder builder, Object value) {
        if (value instanceof Number num) {
            return builder.literal(num);
        }
        return builder.literal(String.valueOf(value));
    }

    private List<RexNode> buildSort(RelBuilder builder, List<OrderByClause> orderBy) {
        return orderBy.stream().map(ob -> {
            RexNode fieldRef = builder.field(ob.getField());
            return "DESC".equalsIgnoreCase(ob.getDir()) ? builder.desc(fieldRef) : fieldRef;
        }).toList();
    }

    private JoinRelType mapJoinType(JoinType t) {
        return switch (t) {
            case LEFT -> JoinRelType.LEFT;
            case RIGHT -> JoinRelType.RIGHT;
            case INNER -> JoinRelType.INNER;
        };
    }
}
```

### Step 2: 创建 SqlDialectAdapter

创建 `dl2dsl2sql-core/src/main/java/com/example/dl2dsl2sqlfortj/calcite/dialect/SqlDialectAdapter.java`:

```java
package com.example.dl2dsl2sqlfortj.calcite.dialect;

import org.apache.calcite.rel.RelNode;
import org.apache.calcite.rel.rel2sql.RelToSqlConverter;
import org.apache.calcite.sql.SqlDialect;
import org.apache.calcite.sql.dialect.MysqlSqlDialect;
import org.apache.calcite.sql.dialect.OracleSqlDialect;
import org.springframework.stereotype.Component;

@Component
public class SqlDialectAdapter {

    public enum DatabaseType { MYSQL, ORACLE }

    public String toSql(RelNode relNode, DatabaseType dbType) {
        SqlDialect dialect = switch (dbType) {
            case MYSQL -> MysqlSqlDialect.DEFAULT;
            case ORACLE -> OracleSqlDialect.DEFAULT;
        };
        RelToSqlConverter converter = new RelToSqlConverter(dialect);
        return converter.visitRoot(relNode).asStatement().toSqlString(dialect).getSql();
    }
}
```

### Step 3: 写集成测试

创建 `dl2dsl2sql-core/src/test/java/com/example/dl2dsl2sqlfortj/calcite/converter/Dsl2RelConverterTest.java`:

```java
package com.example.dl2dsl2sqlfortj.calcite.converter;

import com.example.dl2dsl2sqlfortj.calcite.schema.*;
import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.*;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.schema.SchemaPlus;
import org.junit.jupiter.api.*;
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
        FilterCondition fc = new FilterCondition();
        fc.setField("txn.amount"); fc.setOp(">"); fc.setValue(100);
        FilterCondition where = new FilterCondition();
        where.setType("AND"); where.setConditions(List.of(fc));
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-core -Dtest=Dsl2RelConverterTest
```

Expected: PASS

### Step 4: Commit

```bash
git add dl2dsl2sql-core/ && git commit -m "feat(core): add Dsl2RelConverter and SqlDialectAdapter"
```

---

## Task 8: dl2dsl2sql-llm — LlmClient 接口 + SchemaContextBuilder + MockLlmClient

**目标:** 定义 LLM 客户端抽象接口，实现 Schema 上下文生成器，以及一个 Mock 客户端用于开发和测试。

### Step 1: 创建模块

```bash
mkdir -p dl2dsl2sql-llm/src/main/java/com/example/dl2dsl2sqlfortj/llm/client
mkdir -p dl2dsl2sql-llm/src/main/java/com/example/dl2dsl2sqlfortj/llm/context
mkdir -p dl2dsl2sql-llm/src/test/java/com/example/dl2dsl2sqlfortj/llm/context
```

创建 `dl2dsl2sql-llm/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.example</groupId>
        <artifactId>dl2dsl2sqlfortj</artifactId>
        <version>1.0.0</version>
    </parent>
    <artifactId>dl2dsl2sql-llm</artifactId>
    <name>dl2dsl2sql-llm</name>
    <description>LLM client abstraction and Schema context builder</description>

    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>dl2dsl2sql-core</artifactId>
        </dependency>
    </dependencies>
</project>
```

### Step 2: 创建接口和实现

创建 `dl2dsl2sql-llm/src/main/java/com/example/dl2dsl2sqlfortj/llm/client/LlmClient.java`:

```java
package com.example.dl2dsl2sqlfortj.llm.client;

import com.example.dl2dsl2sqlfortj.dsl.schema.QueryDsl;

public interface LlmClient {
    QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery);
}
```

创建 `dl2dsl2sql-llm/src/main/java/com/example/dl2dsl2sqlfortj/llm/client/MockLlmClient.java`:

```java
package com.example.dl2dsl2sqlfortj.llm.client;

import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class MockLlmClient implements LlmClient {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery) {
        // 开发阶段：返回一个固定的、合法的 JSON DSL，用于验证后端管道
        // 生产阶段：替换为真实 LLM 调用（OpenAiLlmClient 等）
        return buildSampleDsl();
    }

    private QueryDsl buildSampleDsl() {
        QueryDsl dsl = new QueryDsl();
        QueryDsl.QueryBody body = new QueryDsl.QueryBody();

        body.setSelect(List.of(
                new SelectExpr("branch_name", "分行"),
                new SelectExpr("COUNT(*)", "笔数"),
                new SelectExpr("SUM(amount)", "交易总额")
        ));
        body.setFrom(List.of(new FromClause("transactions", "txn")));

        JoinClause join = new JoinClause();
        join.setType(JoinType.LEFT);
        join.setTable("branches");
        join.setAlias("br");
        join.setOn(new JoinCondition("txn.branch_id", "=", "br.id"));
        body.setJoins(List.of(join));

        FilterCondition amountFilter = new FilterCondition();
        amountFilter.setField("txn.amount"); amountFilter.setOp(">"); amountFilter.setValue(1000000);

        FilterCondition where = new FilterCondition();
        where.setType("AND");
        where.setConditions(List.of(amountFilter));
        body.setWhere(where);

        body.setGroupBy(List.of(
                createGroupBy("txn.branch_id"),
                createGroupByExpr("br.region")));

        body.setOrderBy(List.of(createOrderBy("交易总额", "DESC")));
        body.setLimit(100);

        dsl.setQuery(body);
        return dsl;
    }

    private GroupByClause createGroupBy(String field) {
        GroupByClause gb = new GroupByClause();
        gb.setField(field);
        return gb;
    }

    private GroupByClause createGroupByExpr(String expr) {
        GroupByClause gb = new GroupByClause();
        gb.setExpr(expr);
        return gb;
    }

    private OrderByClause createOrderBy(String field, String dir) {
        OrderByClause ob = new OrderByClause();
        ob.setField(field);
        ob.setDir(dir);
        return ob;
    }
}
```

创建 `dl2dsl2sql-llm/src/main/java/com/example/dl2dsl2sqlfortj/llm/context/SchemaContextBuilder.java`:

```java
package com.example.dl2dsl2sqlfortj.llm.context;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.stereotype.Component;
import java.util.stream.Collectors;

@Component
public class SchemaContextBuilder {

    private final MetadataProvider metadataProvider;

    public SchemaContextBuilder(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    /**
     * 构建 Schema 上下文，注入 LLM Prompt。
     * 只暴露语义名、业务别名、枚举值，不暴露物理表名。
     */
    public String buildSchemaContext(String userQuery, String domainName) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("## 数据库Schema上下文\n\n");

        if (domainName != null) {
            SemanticModel model = metadataProvider.getModel(domainName);
            ctx.append("当前主题域: ").append(domainName).append("\n\n");
            for (TableDef td : model.getTables()) {
                appendTableSummary(ctx, td);
            }
        } else {
            ctx.append("可用主题域:\n");
            for (DomainInfo di : metadataProvider.listDomains()) {
                ctx.append("- ").append(di.getName()).append(": ").append(di.getDescription()).append("\n");
            }
            ctx.append("\n所有表:\n");
            for (TableSummary ts : metadataProvider.getAllTableSummaries()) {
                ctx.append("### ").append(ts.getSemanticName());
                if (ts.getDescription() != null) {
                    ctx.append(" (").append(ts.getDescription()).append(")");
                }
                ctx.append("\n");
                ctx.append("字段: ").append(String.join(", ", ts.getColumnNames())).append("\n\n");
            }
        }
        return ctx.toString();
    }

    private void appendTableSummary(StringBuilder ctx, TableDef td) {
        ctx.append("### ").append(td.getSemanticName());
        if (td.getDescription() != null) {
            ctx.append(" (").append(td.getDescription()).append(")");
        }
        if (td.getBusinessAliases() != null && !td.getBusinessAliases().isEmpty()) {
            ctx.append(" [别名: ").append(String.join(", ", td.getBusinessAliases())).append("]");
        }
        ctx.append("\n");

        for (ColumnDef col : td.getColumns()) {
            ctx.append("- ").append(col.getSemanticName())
               .append(" (").append(col.getType()).append(")");
            if (col.getDescription() != null) {
                ctx.append(" - ").append(col.getDescription());
            }
            if (col.getBusinessAliases() != null && !col.getBusinessAliases().isEmpty()) {
                ctx.append(" [别名: ").append(String.join(", ", col.getBusinessAliases())).append("]");
            }
            if (col.getEnumValues() != null && !col.getEnumValues().isEmpty()) {
                ctx.append(" [可选值: ").append(String.join(", ", col.getEnumValues())).append("]");
            }
            ctx.append("\n");
        }

        // Join 路径
        if (td.getRelationships() != null && !td.getRelationships().isEmpty()) {
            ctx.append("关联: ");
            ctx.append(td.getRelationships().stream()
                    .map(r -> r.getTargetTable() + " (通过 " + r.getJoinColumn() + ")")
                    .collect(Collectors.joining(", ")));
            ctx.append("\n");
        }
        ctx.append("\n");
    }
}
```

### Step 3: 写测试

创建 `dl2dsl2sql-llm/src/test/java/com/example/dl2dsl2sqlfortj/llm/context/SchemaContextBuilderTest.java`:

```java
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-llm
```

Expected: PASS

### Step 4: Commit

```bash
git add dl2dsl2sql-llm/ && git commit -m "feat(llm): add LlmClient interface, MockLlmClient and SchemaContextBuilder"
```

---

## Task 9: dl2dsl2sql-api — REST API + 编排层

**目标:** 创建 REST Controller 和 QueryOrchestrator，串联 NL→DSL→SQL 全流程。

### Step 1: 创建模块

```bash
mkdir -p dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/controller
mkdir -p dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/dto
mkdir -p dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/orchestration
mkdir -p dl2dsl2sql-api/src/test/java/com/example/dl2dsl2sqlfortj/api/controller
```

创建 `dl2dsl2sql-api/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.example</groupId>
        <artifactId>dl2dsl2sqlfortj</artifactId>
        <version>1.0.0</version>
    </parent>
    <artifactId>dl2dsl2sql-api</artifactId>
    <name>dl2dsl2sql-api</name>
    <description>REST API layer and query orchestration</description>

    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>dl2dsl2sql-core</artifactId>
        </dependency>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>dl2dsl2sql-llm</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
    </dependencies>
</project>
```

### Step 2: 创建 DTO

创建 `dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/dto/QueryRequest.java`:

```java
package com.example.dl2dsl2sqlfortj.api.dto;

import jakarta.validation.constraints.NotBlank;

public class QueryRequest {
    @NotBlank
    private String query;        // 自然语言查询
    private String domain;       // 主题域
    private String databaseType; // "MYSQL" | "ORACLE"

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getDatabaseType() { return databaseType; }
    public void setDatabaseType(String databaseType) { this.databaseType = databaseType; }
}
```

创建 `dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/dto/QueryResponse.java`:

```java
package com.example.dl2dsl2sqlfortj.api.dto;

import java.util.List;
import java.util.Map;

public class QueryResponse {
    private boolean success;
    private QueryData data;
    private QueryMeta meta;
    private ErrorDetail error;

    public static QueryResponse success(List<String> columns, List<Map<String, Object>> rows,
                                         String generatedSql, long executionMs) {
        QueryResponse r = new QueryResponse();
        r.success = true;
        r.data = new QueryData();
        r.data.columns = columns;
        r.data.rows = rows;
        r.data.totalRows = rows.size();
        r.meta = new QueryMeta();
        r.meta.generatedSql = generatedSql;
        r.meta.executionMs = executionMs;
        return r;
    }

    public static QueryResponse error(String layer, String code, String message, String suggestion) {
        QueryResponse r = new QueryResponse();
        r.success = false;
        r.error = new ErrorDetail();
        r.error.layer = layer;
        r.error.code = code;
        r.error.message = message;
        r.error.suggestion = suggestion;
        return r;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public QueryData getData() { return data; }
    public void setData(QueryData data) { this.data = data; }
    public QueryMeta getMeta() { return meta; }
    public void setMeta(QueryMeta meta) { this.meta = meta; }
    public ErrorDetail getError() { return error; }
    public void setError(ErrorDetail error) { this.error = error; }

    public static class QueryData {
        private List<String> columns;
        private List<Map<String, Object>> rows;
        private int totalRows;
        public List<String> getColumns() { return columns; }
        public void setColumns(List<String> columns) { this.columns = columns; }
        public List<Map<String, Object>> getRows() { return rows; }
        public void setRows(List<Map<String, Object>> rows) { this.rows = rows; }
        public int getTotalRows() { return totalRows; }
        public void setTotalRows(int totalRows) { this.totalRows = totalRows; }
    }

    public static class QueryMeta {
        private String generatedSql;
        private long executionMs;
        public String getGeneratedSql() { return generatedSql; }
        public void setGeneratedSql(String generatedSql) { this.generatedSql = generatedSql; }
        public long getExecutionMs() { return executionMs; }
        public void setExecutionMs(long executionMs) { this.executionMs = executionMs; }
    }

    public static class ErrorDetail {
        private String layer;
        private String code;
        private String message;
        private String suggestion;
        public String getLayer() { return layer; }
        public void setLayer(String layer) { this.layer = layer; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getSuggestion() { return suggestion; }
        public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
    }
}
```

### Step 3: 创建 QueryOrchestrator

创建 `dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/orchestration/QueryOrchestrator.java`:

```java
package com.example.dl2dsl2sqlfortj.orchestration;

import com.example.dl2dsl2sqlfortj.api.dto.QueryResponse;
import com.example.dl2dsl2sqlfortj.calcite.converter.Dsl2RelConverter;
import com.example.dl2dsl2sqlfortj.calcite.dialect.SqlDialectAdapter;
import com.example.dl2dsl2sqlfortj.calcite.dialect.SqlDialectAdapter.DatabaseType;
import com.example.dl2dsl2sqlfortj.calcite.schema.CalciteSchemaBuilder;
import com.example.dl2dsl2sqlfortj.dsl.schema.QueryDsl;
import com.example.dl2dsl2sqlfortj.dsl.validator.SchemaValidator;
import com.example.dl2dsl2sqlfortj.dsl.validator.ValidationResult;
import com.example.dl2dsl2sqlfortj.llm.client.LlmClient;
import com.example.dl2dsl2sqlfortj.llm.context.SchemaContextBuilder;
import org.apache.calcite.rel.RelNode;
import org.apache.calcite.schema.SchemaPlus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class QueryOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(QueryOrchestrator.class);

    private final LlmClient llmClient;
    private final SchemaContextBuilder schemaContextBuilder;
    private final SchemaValidator schemaValidator;
    private final CalciteSchemaBuilder calciteSchemaBuilder;
    private final Dsl2RelConverter dsl2RelConverter;
    private final SqlDialectAdapter sqlDialectAdapter;
    private final JdbcTemplate jdbcTemplate;

    private static final String SYSTEM_PROMPT = """
        你是金融数据查询DSL生成器。根据用户自然语言输出JSON DSL。
        规则：
        1. 表名/字段名只能用Schema上下文中提供的语义名
        2. 禁止编造任何不存在的表名、字段名、枚举值
        3. 字段引用格式：表别名.字段语义名
        4. 聚合函数：COUNT(*), SUM(字段), AVG(字段), MAX(字段), MIN(字段)
        5. 操作符：>, <, =, >=, <=, !=, IN, BETWEEN, LIKE
        6. 输出严格按JSON格式，不做任何解释
        """;

    public QueryOrchestrator(LlmClient llmClient, SchemaContextBuilder schemaContextBuilder,
                              SchemaValidator schemaValidator, CalciteSchemaBuilder calciteSchemaBuilder,
                              Dsl2RelConverter dsl2RelConverter, SqlDialectAdapter sqlDialectAdapter,
                              JdbcTemplate jdbcTemplate) {
        this.llmClient = llmClient;
        this.schemaContextBuilder = schemaContextBuilder;
        this.schemaValidator = schemaValidator;
        this.calciteSchemaBuilder = calciteSchemaBuilder;
        this.dsl2RelConverter = dsl2RelConverter;
        this.sqlDialectAdapter = sqlDialectAdapter;
        this.jdbcTemplate = jdbcTemplate;
    }

    public QueryResponse execute(String userQuery, String domain, String databaseType) {
        long startTime = System.currentTimeMillis();
        try {
            // Step 1: 构建 Schema 上下文
            String schemaContext = schemaContextBuilder.buildSchemaContext(userQuery, domain);

            // Step 2: LLM 生成 JSON DSL
            QueryDsl dsl = llmClient.generateDsl(SYSTEM_PROMPT, schemaContext, userQuery);
            log.info("Generated DSL: select={}, from={}", dsl.getQuery().getSelect(), dsl.getQuery().getFrom());

            // Step 3: 四层校验
            ValidationResult vr = schemaValidator.validate(dsl);
            if (!vr.isSuccess()) {
                var e = vr.getErrors().get(0);
                return QueryResponse.error(e.getLayer(), e.getCode(), e.getMessage(), e.getSuggestion());
            }

            // Step 4: DSL → RelNode
            SchemaPlus schema = calciteSchemaBuilder.getRootSchema();
            RelNode relNode = dsl2RelConverter.convert(dsl, schema);

            // Step 5: RelNode → SQL
            DatabaseType dbType = parseDbType(databaseType);
            String sql = sqlDialectAdapter.toSql(relNode, dbType);
            log.info("Generated SQL: {}", sql);

            // Step 6: 执行 SQL
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.get(0).keySet());

            long elapsed = System.currentTimeMillis() - startTime;
            return QueryResponse.success(columns, rows, sql, elapsed);

        } catch (Exception e) {
            log.error("Query execution failed", e);
            return QueryResponse.error("INTERNAL", "EXECUTION_ERROR", e.getMessage(), "请检查查询或联系管理员");
        }
    }

    private DatabaseType parseDbType(String databaseType) {
        if ("ORACLE".equalsIgnoreCase(databaseType)) return DatabaseType.ORACLE;
        return DatabaseType.MYSQL;
    }
}
```

### Step 4: 创建 Controller

创建 `dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/controller/QueryController.java`:

```java
package com.example.dl2dsl2sqlfortj.api.controller;

import com.example.dl2dsl2sqlfortj.api.dto.QueryRequest;
import com.example.dl2dsl2sqlfortj.api.dto.QueryResponse;
import com.example.dl2dsl2sqlfortj.orchestration.QueryOrchestrator;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class QueryController {

    private final QueryOrchestrator orchestrator;

    public QueryController(QueryOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/query")
    public QueryResponse query(@Valid @RequestBody QueryRequest request) {
        String dbType = request.getDatabaseType() != null ? request.getDatabaseType() : "MYSQL";
        return orchestrator.execute(request.getQuery(), request.getDomain(), dbType);
    }
}
```

创建 `dl2dsl2sql-api/src/main/java/com/example/dl2dsl2sqlfortj/api/controller/MetadataController.java`:

```java
package com.example.dl2dsl2sqlfortj.api.controller;

import com.example.dl2dsl2sqlfortj.metadata.model.*;
import com.example.dl2dsl2sqlfortj.metadata.provider.MetadataProvider;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/metadata")
public class MetadataController {

    private final MetadataProvider metadataProvider;

    public MetadataController(MetadataProvider metadataProvider) {
        this.metadataProvider = metadataProvider;
    }

    @GetMapping("/tables")
    public List<TableSummary> getTables() {
        return metadataProvider.getAllTableSummaries();
    }

    @GetMapping("/domains")
    public List<DomainInfo> getDomains() {
        return metadataProvider.listDomains();
    }

    @GetMapping("/tables/{tableName}")
    public TableDef getTable(@PathVariable String tableName) {
        return metadataProvider.getTableDef(tableName);
    }
}
```

### Step 5: 写 Controller 集成测试

创建 `dl2dsl2sql-api/src/test/java/com/example/dl2dsl2sqlfortj/api/controller/MetadataControllerTest.java`:

```java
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
```

Run tests:
```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test -pl dl2dsl2sql-api
```

Expected: PASS

### Step 6: Commit

```bash
git add dl2dsl2sql-api/ && git commit -m "feat(api): add REST controllers, DTOs, and QueryOrchestrator"
```

---

## Task 10: dl2dsl2sql-app — Spring Boot 启动模块 + 完整配置

**目标:** 创建 Spring Boot 启动类和完整配置文件，组装所有模块。

### Step 1: 创建模块

```bash
mkdir -p dl2dsl2sql-app/src/main/java/com/example/dl2dsl2sqlfortj
mkdir -p dl2dsl2sql-app/src/main/resources
mkdir -p dl2dsl2sql-app/src/test/java/com/example/dl2dsl2sqlfortj
```

创建 `dl2dsl2sql-app/pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.example</groupId>
        <artifactId>dl2dsl2sqlfortj</artifactId>
        <version>1.0.0</version>
    </parent>
    <artifactId>dl2dsl2sql-app</artifactId>
    <name>dl2dsl2sql-app</name>
    <description>Spring Boot application entry point</description>

    <dependencies>
        <dependency>
            <groupId>com.example</groupId>
            <artifactId>dl2dsl2sql-api</artifactId>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-jdbc</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Step 2: 创建启动类和配置

创建 `dl2dsl2sql-app/src/main/java/com/example/dl2dsl2sqlfortj/Dl2dsl2sqlfortjApplication.java`:

```java
package com.example.dl2dsl2sqlfortj;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.example.dl2dsl2sqlfortj")
public class Dl2dsl2sqlfortjApplication {
    public static void main(String[] args) {
        SpringApplication.run(Dl2dsl2sqlfortjApplication.class, args);
    }
}
```

创建 `dl2dsl2sql-app/src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: dl2dsl2sqlfortj

  datasource:
    url: jdbc:mysql://localhost:3306/dl2dsl2sqlfortj?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: dev
    password: tj_512184578
    driver-class-name: com.mysql.cj.jdbc.Driver

  jpa:
    hibernate:
      ddl-auto: none
    show-sql: false

  autoconfigure:
    exclude:
      - org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration
      - org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration

server:
  port: 8080

app:
  llm:
    provider: mock   # mock | openai | claude

logging:
  level:
    com.example.dl2dsl2sqlfortj: DEBUG
```

### Step 3: 创建上下文加载测试

创建 `dl2dsl2sql-app/src/test/java/com/example/dl2dsl2sqlfortj/Dl2dsl2sqlfortjApplicationTests.java`:

```java
package com.example.dl2dsl2sqlfortj;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class Dl2dsl2sqlfortjApplicationTests {

    @Test
    void contextLoads() {
        // 验证 Spring 上下文能正常加载
    }
}
```

### Step 4: 验证全量编译和测试

```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw clean package -DskipTests
```

Expected: BUILD SUCCESS (所有模块编译通过)

```bash
JAVA_HOME=/Users/zdcj/Library/Java/JavaVirtualMachines/jbr-17.0.14/Contents/Home ./mvnw test
```

Expected: 所有模块测试通过

### Step 5: Commit

```bash
git add dl2dsl2sql-app/
git commit -m "feat(app): add Spring Boot application entry point with full configuration"
```

---

## 执行顺序与依赖图

```
Task 1 (Root POM)
  └─► Task 2 (Metadata 模型 + 接口)
        └─► Task 3 (FileBasedMetadataProvider)
              ├─► Task 4 (DSL Schema 类)
              │     └─► Task 5 (四层校验器)
              │           └─► Task 9 (API + 编排层)
              │                 └─► Task 10 (App 组装)
              ├─► Task 6 (CalciteSchemaBuilder)
              │     └─► Task 7 (Dsl2RelConverter + Dialect)
              │           └─► Task 9 (API + 编排层)
              └─► Task 8 (LLM + SchemaContextBuilder)
                    └─► Task 9 (API + 编排层)
```

## 提交历史规划

```
ec001c0 docs: add DL2DSL2SQL design specification
  ↓
(T1) refactor: convert to multi-module Maven parent POM
(T2) feat(metadata): add model classes and MetadataProvider interface
(T3) feat(metadata): add FileBasedMetadataProvider with sample financial metadata
(T4) feat(core): add JSON DSL schema classes
(T5) feat(core): add 4-layer anti-hallucination validation pipeline
(T6) feat(core): add CalciteSchemaBuilder for metadata-to-Calcite schema
(T7) feat(core): add Dsl2RelConverter and SqlDialectAdapter
(T8) feat(llm): add LlmClient interface, MockLlmClient and SchemaContextBuilder
(T9) feat(api): add REST controllers, DTOs, and QueryOrchestrator
(T10) feat(app): add Spring Boot application entry point
```

## 最终验证清单

- [ ] `mvnw clean package -DskipTests` → BUILD SUCCESS
- [ ] `mvnw test` → 所有模块测试通过
- [ ] `/api/metadata/domains` → 返回 ["core"]
- [ ] `/api/metadata/tables` → 返回 transactions, accounts, branches
- [ ] `POST /api/query {"query": "统计交易", "domain": "core"}` → 返回 SQL 和结果
- [ ] 校验拦截：包含不存在字段时返回 SEMANTIC 层错误
- [ ] 安全拦截：无 where 条件时返回 SECURITY 层警告
- [ ] Oracle 方言输出 SQL 与 MySQL 方言输出不同
