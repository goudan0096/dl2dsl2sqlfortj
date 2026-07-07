package com.example.dl2dsl2sqlfortj.llm.client;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.example.dl2dsl2sqlfortj.dsl.schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.llm.provider", havingValue = "claude")
public class AnthropicLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);

    private final AnthropicClient client;
    private final ObjectMapper mapper;

    private static final String DSL_SCHEMA_DESC = """
        {
          "query": {
            "select": [{"expr": "字段名或聚合函数如COUNT(*)", "alias": "别名"}],
            "from": [{"table": "语义表名", "alias": "表别名"}],
            "joins": [{"type": "INNER|LEFT|RIGHT", "table": "语义表名", "alias": "别名",
                       "on": {"left": "左表.字段", "op": "=", "right": "右表.字段"}}],
            "where": {"type": "AND|OR", "conditions": [
                       {"field": "表别名.字段", "op": ">|<|=|>=|<=|!=|IN|BETWEEN|LIKE", "value": 值}]},
            "groupBy": [{"field": "表别名.字段"}],
            "having": {"type": "AND", "conditions": [{"field": "聚合表达式", "op": ">", "value": 值}]},
            "orderBy": [{"field": "字段或select别名", "dir": "ASC|DESC"}],
            "limit": 数字
          }
        }
        """;

    public AnthropicLlmClient() {
        this.client = AnthropicOkHttpClient.fromEnv();
        this.mapper = new ObjectMapper();
        log.info("AnthropicLlmClient initialized, using Claude API");
    }

    @Override
    public QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery) {
        String fullPrompt = systemPrompt + "\n\n" +
            "## JSON DSL 格式规范\n" +
            "你必须输出以下格式的 JSON DSL：\n" + DSL_SCHEMA_DESC + "\n\n" +
            schemaContext + "\n\n" +
            "## 用户查询\n" + userQuery + "\n\n" +
            "请输出 JSON DSL（仅输出 JSON，不要包含其他文字）：";

        log.debug("Calling Claude API, prompt length: {}", fullPrompt.length());

        MessageCreateParams params = MessageCreateParams.builder()
            .model("claude-opus-4-8")
            .maxTokens(4096L)
            .addUserMessage(fullPrompt)
            .build();

        try {
            var response = client.messages().create(params);
            String text = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(tb -> tb.text())
                .reduce("", String::concat)
                .trim();

            log.debug("Claude response length: {}", text.length());

            // 提取 JSON（去除可能的 markdown 代码块包裹）
            String json = extractJson(text);
            QueryDsl dsl = mapper.readValue(json, QueryDsl.class);

            log.info("Claude generated DSL: {} select fields, from table '{}'",
                dsl.getQuery().getSelect().size(),
                dsl.getQuery().getFrom().get(0).getTable());

            return dsl;

        } catch (Exception e) {
            log.error("Claude API call failed", e);
            throw new RuntimeException("LLM 生成 DSL 失败: " + e.getMessage(), e);
        }
    }

    /** 从 LLM 响应中提取 JSON（处理 ```json ... ``` 包裹） */
    private String extractJson(String text) {
        int jsonStart = text.indexOf('{');
        int jsonEnd = text.lastIndexOf('}');
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            return text.substring(jsonStart, jsonEnd + 1);
        }
        return text;
    }
}
