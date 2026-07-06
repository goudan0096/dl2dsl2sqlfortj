package com.example.dl2dsl2sqlfortj.llm.client;

import com.example.dl2dsl2sqlfortj.dsl.schema.QueryDsl;

public interface LlmClient {
    QueryDsl generateDsl(String systemPrompt, String schemaContext, String userQuery);
}
