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
