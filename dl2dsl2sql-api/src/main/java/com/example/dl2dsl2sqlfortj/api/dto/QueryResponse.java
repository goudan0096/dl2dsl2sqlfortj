package com.example.dl2dsl2sqlfortj.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class QueryResponse {
    private boolean success;
    private QueryData data;
    private QueryMeta meta;
    private ErrorDetail error;

    public static QueryResponse success(List<Map<String, Object>> rows, List<String> columns,
                                         String generatedSql, long executionMs, String dslJson) {
        QueryResponse r = new QueryResponse();
        r.success = true;
        r.data = new QueryData();
        r.data.columns = columns;
        r.data.rows = rows;
        r.data.totalRows = rows.size();
        r.meta = new QueryMeta();
        r.meta.generatedSql = generatedSql;
        r.meta.executionMs = executionMs;
        r.meta.dslJson = dslJson;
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
        private String dslJson;
        private String generatedSql;
        private long executionMs;
        public String getDslJson() { return dslJson; }
        public void setDslJson(String dslJson) { this.dslJson = dslJson; }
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
