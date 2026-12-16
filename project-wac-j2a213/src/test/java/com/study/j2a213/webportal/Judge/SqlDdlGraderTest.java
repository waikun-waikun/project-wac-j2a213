package com.study.j2a213.webportal.Judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class SqlDdlGraderTest {

    @Test
    void parsesCreateAndDropTableStatementsWithCommentsAndQuotedValues() {
        List<SqlDdlGrader.ParsedDdl> statements =
                SqlDdlGrader.parseStatements("""
                    -- create an example table
                    CREATE TABLE sample (
                        id INTEGER PRIMARY KEY,
                        message VARCHAR(40) DEFAULT 'hello; world'
                    );
                    DROP TABLE IF EXISTS old_sample;
                    """);

        assertEquals(2, statements.size());
        assertEquals(SqlDdlGrader.DdlKind.CREATE, statements.get(0).kind());
        assertEquals("sample", statements.get(0).tableName());
        assertEquals(SqlDdlGrader.DdlKind.DROP, statements.get(1).kind());
        assertEquals("old_sample", statements.get(1).tableName());
    }

    @Test
    void rejectsStatementsThatCouldEscapeTheDdlSandbox() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SqlDdlGrader.parseStatements(
                        "DROP TABLE public.user_m"));
        assertThrows(
                IllegalArgumentException.class,
                () -> SqlDdlGrader.parseStatements(
                        "CREATE TABLE sample (id INTEGER); DELETE FROM user_m"));
        assertThrows(
                IllegalArgumentException.class,
                () -> SqlDdlGrader.parseStatements(
                        "DROP SCHEMA public CASCADE"));
    }
}
