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
