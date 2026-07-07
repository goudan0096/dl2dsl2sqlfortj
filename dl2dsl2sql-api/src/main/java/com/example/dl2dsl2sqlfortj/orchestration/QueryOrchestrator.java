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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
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
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        你是金融数据查询DSL生成器。根据用户自然语言输出JSON DSL。
        规则：
        1. 表名/字段名只能用Schema上下文中列出的英文语义名（不是中文别名），禁止使用中文名
        2. 禁止编造任何不存在的表名、字段名、枚举值
        3. 字段引用格式：表别名.字段语义名（英文），如 m.user_id、t.status
        4. 聚合函数：COUNT(*), SUM(字段), AVG(字段), MAX(字段), MIN(字段)
        5. 操作符：>, <, =, >=, <=, !=, IN, BETWEEN, LIKE
        6. 输出严格按JSON格式，不做任何解释
        7. 所有查询必须加 where 条件（可以是 id > 0 这样的基础过滤）
        8. 所有查询必须加 limit（默认 100）
        9. 联表用 joins，类型 INNER|LEFT|RIGHT:
           {"joins": [{"type": "LEFT", "table": "todo", "alias": "t",
           "on": {"left": "m.id", "op": "=", "right": "t.memo_id"}}]}
        """;

    private static final String SEP = "=".repeat(60);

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
        this.objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public QueryResponse execute(String userQuery, String domain, String databaseType) {
        long startTime = System.currentTimeMillis();
        try {
            // Step 1: 构建 Schema 上下文
            String schemaContext = schemaContextBuilder.buildSchemaContext(userQuery, domain);

            // Step 2: LLM 生成 JSON DSL
            QueryDsl dsl = llmClient.generateDsl(SYSTEM_PROMPT, schemaContext, userQuery);
            String dslJson = objectMapper.writeValueAsString(dsl);
            log.info("\n{}", formatSection("LLM 输出的 JSON DSL", dslJson));

            // Step 3: 四层校验
            ValidationResult vr = schemaValidator.validate(dsl);
            if (!vr.isSuccess()) {
                var e = vr.getErrors().get(0);
                log.warn("\n{}", formatSection("校验失败 [" + e.getLayer() + "]",
                        "Code: " + e.getCode() + "\nMessage: " + e.getMessage()));
                return QueryResponse.error(e.getLayer(), e.getCode(), e.getMessage(), e.getSuggestion());
            }
            log.info("校验通过 (4层全部OK)\n");

            // Step 4: DSL → RelNode
            SchemaPlus schema = calciteSchemaBuilder.getRootSchema();
            RelNode relNode = dsl2RelConverter.convert(dsl, schema);

            // Step 5: RelNode → SQL
            DatabaseType dbType = parseDbType(databaseType);
            String sql = sqlDialectAdapter.toSql(relNode, dbType);
            log.info("\n{}", formatSection("生成的 SQL (" + dbType + ")", sql));

            // Step 6: 执行 SQL
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            List<String> columns = rows.isEmpty() ? List.of() : new ArrayList<>(rows.get(0).keySet());

            long elapsed = System.currentTimeMillis() - startTime;
            log.info("\n{}", formatSection("查询结果", rows.size() + " 行 | " + elapsed + "ms"));
            return QueryResponse.success(rows, columns, sql, elapsed, dslJson);

        } catch (Exception e) {
            log.error("\n{}", formatSection("执行失败", e.getMessage()), e);
            return QueryResponse.error("INTERNAL", "EXECUTION_ERROR", e.getMessage(), "请检查查询或联系管理员");
        }
    }

    private DatabaseType parseDbType(String databaseType) {
        if ("ORACLE".equalsIgnoreCase(databaseType)) return DatabaseType.ORACLE;
        return DatabaseType.MYSQL;
    }

    private String formatSection(String title, String body) {
        return "\n" + SEP + "\n  " + title + "\n" + SEP + "\n" + body + "\n" + SEP;
    }
}
