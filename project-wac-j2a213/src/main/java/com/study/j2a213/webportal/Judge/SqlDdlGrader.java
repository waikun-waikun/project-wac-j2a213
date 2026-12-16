package com.study.j2a213.webportal.Judge;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SqlDdlGrader {

    private static final Logger logger =
            LoggerFactory.getLogger(SqlDdlGrader.class);
    private static final int MAX_STATEMENTS = 20;
    private static final Pattern CREATE_TABLE = Pattern.compile(
            "(?is)^CREATE\\s+TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "([a-z_][a-z0-9_]*)\\s*\\(.*\\)$");
    private static final Pattern DROP_TABLE = Pattern.compile(
            "(?is)^DROP\\s+TABLE\\s+(?:IF\\s+EXISTS\\s+)?"
                    + "([a-z_][a-z0-9_]*)(?:\\s+(?:CASCADE|RESTRICT))?$");

    private final DataSource dataSource;

    public SqlDdlGrader(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public DdlResult grade(String submittedSql, String answerSql) {
        List<ParsedDdl> submitted;
        List<ParsedDdl> answer;
        try {
            submitted = parseStatements(submittedSql);
            answer = parseStatements(answerSql);
        } catch (IllegalArgumentException e) {
            return new DdlResult(false, e.getMessage(), "");
        }

        Set<String> initialTables = requiredInitialTables(answer);

        try (Connection connection = dataSource.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                String submittedResult =
                        runIsolated(connection, submitted, initialTables);
                String answerResult =
                        runIsolated(connection, answer, initialTables);
                connection.rollback();
                return new DdlResult(
                        submittedResult.equals(answerResult),
                        submittedResult,
                        answerResult);
            } finally {
                connection.rollback();
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException e) {
            logger.warn("SQL DDL採点に失敗しました。", e);
            return new DdlResult(
                    false,
                    "DDL採点に失敗しました: " + e.getMessage(),
                    "");
        }
    }

    static List<ParsedDdl> parseStatements(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("SQLが空です。");
        }

        List<String> sqlStatements = splitStatements(sql);
        if (sqlStatements.isEmpty() || sqlStatements.size() > MAX_STATEMENTS) {
            throw new IllegalArgumentException(
                    "CREATE TABLEまたはDROP TABLEを1～20文で指定してください。");
        }

        List<ParsedDdl> parsed = new ArrayList<>();
        for (String statement : sqlStatements) {
            Matcher create = CREATE_TABLE.matcher(statement);
            if (create.matches()) {
                parsed.add(new ParsedDdl(
                        DdlKind.CREATE,
                        create.group(1).toLowerCase(Locale.ROOT),
                        statement));
                continue;
            }

            Matcher drop = DROP_TABLE.matcher(statement);
            if (drop.matches()) {
                parsed.add(new ParsedDdl(
                        DdlKind.DROP,
                        drop.group(1).toLowerCase(Locale.ROOT),
                        statement));
                continue;
            }

            throw new IllegalArgumentException(
                    "採点できるSQLは、スキーマ名を付けないCREATE TABLE / DROP TABLE文のみです。");
        }
        return List.copyOf(parsed);
    }

    private String runIsolated(
            Connection connection,
            List<ParsedDdl> statements,
            Set<String> initialTables) throws SQLException {
        Savepoint savepoint = connection.setSavepoint();
        try {
            try (Statement setup = connection.createStatement()) {
                setup.execute("CREATE TEMP TABLE \"__judge_init\" (id INTEGER)");
                setup.execute("DROP TABLE \"__judge_init\"");
                setup.execute("SET LOCAL search_path TO pg_temp");
                for (String tableName : initialTables) {
                    setup.execute(
                            "CREATE TEMP TABLE "
                                    + quoteIdentifier(tableName)
                                    + " (id INTEGER)");
                }
            }

            for (ParsedDdl statement : statements) {
                String sql = statement.sql();
                if (statement.kind() == DdlKind.CREATE) {
                    sql = sql.replaceFirst(
                            "(?i)^CREATE\\s+TABLE",
                            "CREATE TEMP TABLE");
                }
                try (Statement execution = connection.createStatement()) {
                    execution.execute(sql);
                }
            }
            return schemaSnapshot(connection);
        } finally {
            connection.rollback(savepoint);
        }
    }

    private String schemaSnapshot(Connection connection) throws SQLException {
        String temporarySchema;
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("""
                    SELECT nspname
                    FROM pg_namespace
                    WHERE oid = pg_my_temp_schema()
                    """)) {
            if (!result.next()) {
                throw new SQLException("一時スキーマを取得できませんでした。");
            }
            temporarySchema = result.getString(1);
        }

        StringBuilder snapshot = new StringBuilder();
        try (var statement = connection.prepareStatement("""
                SELECT table_name, column_name, ordinal_position, data_type,
                       udt_name, is_nullable, COALESCE(column_default, '')
                FROM information_schema.columns
                WHERE table_schema = ?
                ORDER BY table_name, ordinal_position
                """)) {
            statement.setString(1, temporarySchema);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    snapshot.append("COLUMN|")
                            .append(result.getString("table_name")).append('|')
                            .append(result.getString("column_name")).append('|')
                            .append(result.getInt("ordinal_position")).append('|')
                            .append(result.getString("data_type")).append('|')
                            .append(result.getString("udt_name")).append('|')
                            .append(result.getString("is_nullable")).append('|')
                            .append(result.getString(7)).append('\n');
                }
            }
        }
        try (var statement = connection.prepareStatement("""
                SELECT tc.table_name, tc.constraint_type,
                       pg_get_constraintdef(c.oid)
                FROM information_schema.table_constraints tc
                JOIN pg_namespace n ON n.nspname = tc.constraint_schema
                JOIN pg_constraint c
                  ON c.conname = tc.constraint_name
                 AND c.connamespace = n.oid
                WHERE n.nspname = ?
                ORDER BY tc.table_name, tc.constraint_type,
                         pg_get_constraintdef(c.oid)
                """)) {
            statement.setString(1, temporarySchema);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    snapshot.append("CONSTRAINT|")
                            .append(result.getString(1)).append('|')
                            .append(result.getString(2)).append('|')
                            .append(result.getString(3)).append('\n');
                }
            }
        }
        return snapshot.toString();
    }

    private Set<String> requiredInitialTables(List<ParsedDdl> statements) {
        Set<String> required = new LinkedHashSet<>();
        Set<String> created = new LinkedHashSet<>();
        for (ParsedDdl statement : statements) {
            if (statement.kind() == DdlKind.CREATE) {
                created.add(statement.tableName());
            } else if (!created.contains(statement.tableName())) {
                required.add(statement.tableName());
            }
        }
        return required;
    }

    private String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        boolean lineComment = false;
        boolean blockComment = false;

        for (int index = 0; index < sql.length(); index++) {
            char character = sql.charAt(index);
            char next = index + 1 < sql.length()
                    ? sql.charAt(index + 1)
                    : '\0';

            if (lineComment) {
                if (character == '\n') {
                    lineComment = false;
                    current.append('\n');
                }
                continue;
            }
            if (blockComment) {
                if (character == '*' && next == '/') {
                    blockComment = false;
                    index++;
                }
                continue;
            }
            if (!singleQuoted && !doubleQuoted
                    && character == '-' && next == '-') {
                lineComment = true;
                index++;
                continue;
            }
            if (!singleQuoted && !doubleQuoted
                    && character == '/' && next == '*') {
                blockComment = true;
                index++;
                continue;
            }
            if (character == '\'' && !doubleQuoted) {
                current.append(character);
                if (singleQuoted && next == '\'') {
                    current.append(next);
                    index++;
                } else {
                    singleQuoted = !singleQuoted;
                }
                continue;
            }
            if (character == '"' && !singleQuoted) {
                current.append(character);
                if (doubleQuoted && next == '"') {
                    current.append(next);
                    index++;
                } else {
                    doubleQuoted = !doubleQuoted;
                }
                continue;
            }
            if (character == ';' && !singleQuoted && !doubleQuoted) {
                addStatement(statements, current);
                continue;
            }
            current.append(character);
        }

        if (singleQuoted || doubleQuoted || blockComment) {
            throw new IllegalArgumentException("SQLの引用符またはコメントが閉じていません。");
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(
            List<String> statements,
            StringBuilder current) {
        String statement = current.toString().trim();
        current.setLength(0);
        if (!statement.isBlank()) {
            statements.add(statement);
        }
    }

    public record DdlResult(
            boolean correct,
            String submittedSchema,
            String answerSchema) {
    }

    enum DdlKind {
        CREATE,
        DROP
    }

    record ParsedDdl(DdlKind kind, String tableName, String sql) {
    }
}
