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
