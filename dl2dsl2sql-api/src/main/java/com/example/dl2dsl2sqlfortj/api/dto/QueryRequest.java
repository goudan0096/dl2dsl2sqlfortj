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
