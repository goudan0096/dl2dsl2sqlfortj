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
