package com.study.j2a213.webportal.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.j2a213.webportal.Judge.SqlDdlGrader;

import org.springframework.stereotype.Service;

@Service 
public class JudgeService {
    //DBの出力結果を表形式に丸めるか、Map形式で出すか考えたまま終わったよ
    private final DataSource dataSource;

private final LoginService loginService;
    private final ProgramExecutionService programExecutionService;
    private final ObjectMapper objectMapper;
    private final SqlDdlGrader sqlDdlGrader;

    public JudgeService(
            DataSource dataSource,
            LoginService loginService,
            ProgramExecutionService programExecutionService,
            ObjectMapper objectMapper,
            SqlDdlGrader sqlDdlGrader) {
    this.dataSource = dataSource;
    this.loginService = loginService;
        this.programExecutionService = programExecutionService;
        this.objectMapper = objectMapper;
        this.sqlDdlGrader = sqlDdlGrader;
}

    public List<Map<String, Object>> ResultTable(ResultSet rs)
        throws SQLException {

    List<Map<String, Object>> result = new ArrayList<>();

    ResultSetMetaData meta = rs.getMetaData();
    int columnCount = meta.getColumnCount();

    while (rs.next()) {

        Map<String, Object> row = new LinkedHashMap<>();

        for (int i = 1; i <= columnCount; i++) {

            String columnName = meta.getColumnLabel(i);

            Object value = rs.getObject(i);

            row.put(columnName, value);
        }

        result.add(row);
    }

    return result;
}
public int getDisplayWidth(String text) {

    int width = 0;

    for (int i = 0; i < text.length();) {

        int c = text.codePointAt(i);
        i += Character.charCount(c);

        // 結合文字などは幅0
        int type = Character.getType(c);

        if (type == Character.NON_SPACING_MARK ||
            type == Character.ENCLOSING_MARK ||
            type == Character.FORMAT) {
            continue;
        }

        // 半角文字
        if (c <= 0x00FF ||
            (c >= 0xFF61 && c <= 0xFF9F)) {
            width += 1;
        }
        // 全角文字
        else {
            width += 2;
        }
    }

    return width;
}
public String padLeft(String text, int width) {

    int space = width - getDisplayWidth(text);

    return " ".repeat(Math.max(0, space)) + text;
}

public String padRight(String text, int width) {

    int space = width - getDisplayWidth(text);

    return text + " ".repeat(Math.max(0, space));
}

    public String TableToString(List<Map<String, Object>> data) {

    if (data == null || data.isEmpty()) {
        return "データがありません";
    }

    StringBuilder sb = new StringBuilder();

    List<String> columns =
        new ArrayList<>(data.get(0).keySet());

    int columnCount = columns.size();

    int[] widths = new int[columnCount];

    boolean[] numeric = new boolean[columnCount];

    // 初期設定
    for (int i = 0; i < columnCount; i++) {
        widths[i] = getDisplayWidth(columns.get(i));
        numeric[i] = true;
    }

    // 最大表示幅を計算
    for (Map<String, Object> row : data) {

        for (int i = 0; i < columnCount; i++) {

            Object value = row.get(columns.get(i));

            String text = value == null
            ? "NULL"
            : value.toString()
            .replace("\r", "\\r")
            .replace("\n", "\\n")
            .replace("\t", "\\t");
            widths[i] = Math.max(
                widths[i],
                getDisplayWidth(text)
            );

            if (value != null && !(value instanceof Number)) {
                numeric[i] = false;
            }
        }
    }

    // 横線
    StringBuilder line = new StringBuilder();

    for (int i = 0; i < columnCount; i++) {

        line.append("-".repeat(widths[i]));

        if (i < columnCount - 1) {
            line.append("-+-");
        }
    }

String border = line.toString();
// 列名
for (int i = 0; i < columnCount; i++) {
    sb.append(padRight(columns.get(i), widths[i]));

    if (i < columnCount - 1) {
        sb.append(" | ");
    }
}

sb.append("\n");
sb.append(border).append("\n");

// データ
for (int r = 0; r < data.size(); r++) {

    Map<String, Object> row = data.get(r);

    for (int i = 0; i < columnCount; i++) {

        Object value = row.get(columns.get(i));

        String text = value == null
        ? "NULL"
        : value.toString()
        .replace("\r", "\\r")
        .replace("\n", "\\n")
        .replace("\t", "\\t");
        if (numeric[i]) {
            sb.append(padLeft(text, widths[i]));
        } else {
            sb.append(padRight(text, widths[i]));
        }

        if (i < columnCount - 1) {
            sb.append(" | ");
        }
    }

    sb.append("\n");

    if (r < data.size() - 1) {
        sb.append(border).append("\n");
    }
    
}
System.out.println("TableToStringの出力");
System.out.print(sb.toString());
System.out.println("出力終了");
    return sb.toString();
}


public void akino(String text, String result, boolean ok) {
    throw new IllegalStateException(
        "taskIdを指定せずにakinoを呼び出すことはできません。"
    );
}

    public void akino(String text,String Result,boolean ok,int taskId){
        akino(text, Result, ok, taskId, null);
    }

    public void akino(
            String text,
            String result,
            boolean correct,
            int taskId,
            Long testcaseSetId) {
        String SQL = """
            INSERT INTO task_k
                (user_id, task_id, submitted_at, result, text, kekka,
                testcase_set_id)
            VALUES (?, ?, now(), ?, ?, ?, ?)
            """;

        try (Connection c = dataSource.getConnection();
            PreparedStatement ps = c.prepareStatement(SQL)){
            System.out.println("秋野メソッド開始");

            ps.setString(1, loginService.getLoginUserId());
            ps.setInt(2, taskId);
            ps.setBoolean(3, correct);
            ps.setString(4, text);
            ps.setString(5, result);
            ps.setObject(6, testcaseSetId);
            ps.executeUpdate();
        }catch (SQLException e){
            System.out.println("うゆうゆチャンネル");
            e.printStackTrace();
        }
    }
    

    public void Judge(String Path, String Ans_Dir, String ex) {
        System.out.println("Judgeメソッド開始");
        System.out.println("Path：" + Path);
        System.out.println("Ans_Dir：" + Ans_Dir);
        System.out.println("ex：" + ex);

        try {
            if (".java".equalsIgnoreCase(ex)) {
                Java(Path, Ans_Dir);
            } else if (".py".equalsIgnoreCase(ex)) {
                Python(Path, Ans_Dir);
            } else if (".sql".equalsIgnoreCase(ex)) {
                String sql = java.nio.file.Files.readString(
                        java.nio.file.Path.of(Path), StandardCharsets.UTF_8);
                String[] tokens = sql.stripLeading().split("\\s+", 2);
                if (tokens.length == 0 || tokens[0].isBlank()) {
                    throw new IllegalArgumentException("SQLが空です。");
                }

                switch (tokens[0].toUpperCase(java.util.Locale.ROOT)) {
                    case "SELECT" -> DB_Select(Path, Ans_Dir);
                    case "INSERT" -> DB_Insert(Path, Ans_Dir);
                    case "DELETE" -> DB_Delete(Path, Ans_Dir);
                    default -> System.out.println("未対応のSQL文です。");
                }
            } else {
                throw new IllegalArgumentException("対応していないファイル形式です: " + ex);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void Judge(String path, String answerPath, String extension, int taskId) {
        if (".sql".equalsIgnoreCase(extension)) {
            judgeSql(path, taskId);
            return;
        }
        if (!".java".equalsIgnoreCase(extension)
                && !".py".equalsIgnoreCase(extension)) {
            akino("", "対応していないファイル形式です: " + extension, false, taskId);
            return;
        }

        String sourceCode;
        try {
            sourceCode = java.nio.file.Files.readString(
                    java.nio.file.Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            akino("", "提出ファイルを読み込めませんでした: " + e.getMessage(), false, taskId);
            return;
        }

        try {
            String answerCode = loadAnswerSource(taskId, answerPath);
            Long testcaseSetId = loadLatestTestcaseSetId(taskId);
            List<StoredTestcase> testcases =
                    loadTestcases(taskId, testcaseSetId);
            List<StoredTestcase> casesToRun = testcases.isEmpty()
                    ? List.of(new StoredTestcase(List.of(), "", null))
                    : testcases;
            StringBuilder result = new StringBuilder();
            boolean correct = true;

            for (int index = 0; index < casesToRun.size(); index++) {
                StoredTestcase testcase = casesToRun.get(index);
                String actual = programExecutionService.execute(
                        sourceCode,
                        extension,
                        testcase.args(),
                        testcase.stdin());
                String expected = testcase.expectedOutput() == null
                        ? programExecutionService.execute(
                                answerCode,
                                extension,
                                testcase.args(),
                                testcase.stdin())
                        : testcase.expectedOutput().strip();

                if (index > 0) {
                    result.append('\n');
                }
                result.append("テストケース ").append(index + 1)
                        .append(": ").append(actual);
                if (!expected.equals(actual)) {
                    correct = false;
                }
            }

            akino(sourceCode, result.toString(), correct, taskId, testcaseSetId);
            System.out.println(correct ? "正解！！" : "不正解！！");
        } catch (SQLException | IOException e) {
            e.printStackTrace();
            akino(sourceCode, "テストケースの読み込みに失敗しました: " + e.getMessage(),
                    false, taskId);
        } catch (RuntimeException e) {
            e.printStackTrace();
            akino(sourceCode, e.getMessage(), false, taskId);
        }
    }

    private void judgeSql(String studentPath, int taskId) {
        String studentSql;
        String answerSql;
        try {
            studentSql = java.nio.file.Files.readString(
                    java.nio.file.Path.of(studentPath), StandardCharsets.UTF_8);
            answerSql = loadAnswerSource(taskId, "");
        } catch (IOException | SQLException e) {
            akino("", "SQLファイルを読み込めませんでした: " + e.getMessage(),
                    false, taskId);
            return;
        }

        try {
            String keyword = firstSqlKeyword(studentSql);
            switch (keyword) {
                case "CREATE", "DROP" -> {
                    SqlDdlGrader.DdlResult result =
                            sqlDdlGrader.grade(studentSql, answerSql);
                    akino(
                            studentSql,
                            result.submittedSchema()
                                    + "\n模範解答:\n" + result.answerSchema(),
                            result.correct(),
                            taskId);
                }
                case "SELECT" -> gradeSqlSelect(
                        studentSql, answerSql, taskId);
                case "INSERT" -> gradeSqlMutation(
                        studentSql, answerSql, "user_m", true, taskId);
                case "DELETE" -> gradeSqlMutation(
                        studentSql, answerSql, "user_d", false, taskId);
                default -> akino(
                        studentSql,
                        "未対応のSQL文です: " + keyword,
                        false,
                        taskId);
            }
        } catch (SQLException | RuntimeException e) {
            akino(studentSql, "SQLの採点に失敗しました: " + e.getMessage(),
                    false, taskId);
        }
    }

    private String firstSqlKeyword(String sql) {
        String remaining = sql;
        while (true) {
            remaining = remaining.stripLeading();
            if (remaining.startsWith("--")) {
                int lineEnd = remaining.indexOf('\n');
                remaining = lineEnd < 0 ? "" : remaining.substring(lineEnd + 1);
            } else if (remaining.startsWith("/*")) {
                int commentEnd = remaining.indexOf("*/", 2);
                remaining = commentEnd < 0
                        ? ""
                        : remaining.substring(commentEnd + 2);
            } else {
                break;
            }
        }
        String[] tokens = remaining.split("\\s+", 2);
        return tokens.length == 0
                ? ""
                : tokens[0].replace(";", "").toUpperCase(java.util.Locale.ROOT);
    }

    private void gradeSqlSelect(
            String studentSql,
            String answerSql,
            int taskId) throws SQLException {
        List<Map<String, Object>> actual = selectSql(studentSql);
        List<Map<String, Object>> expected = selectSql(answerSql);
        akino(
                studentSql,
                actual.toString(),
                actual.equals(expected),
                taskId);
    }

    private List<Map<String, Object>> selectSql(String sql) throws SQLException {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            return ResultTable(result);
        }
    }

    private void gradeSqlMutation(
            String studentSql,
            String answerSql,
            String tableName,
            boolean insert,
            int taskId) throws SQLException {
        List<Map<String, Object>> actual =
                mutationSql(studentSql, tableName, insert);
        List<Map<String, Object>> expected =
                mutationSql(answerSql, tableName, insert);
        akino(
                studentSql,
                actual.toString(),
                actual.equals(expected),
                taskId);
    }

    private List<Map<String, Object>> mutationSql(
            String sql,
            String tableName,
            boolean insert) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                List<Map<String, Object>> before;
                try (Statement statement = connection.createStatement();
                        ResultSet result = statement.executeQuery(
                                "SELECT * FROM " + tableName)) {
                    before = ResultTable(result);
                }
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate(sql);
                }
                List<Map<String, Object>> after;
                try (Statement statement = connection.createStatement();
                        ResultSet result = statement.executeQuery(
                                "SELECT * FROM " + tableName)) {
                    after = ResultTable(result);
                }
                return CompareTable(before, after, insert);
            } finally {
                connection.rollback();
            }
        }
    }

    private String loadAnswerSource(int taskId, String answerPath)
            throws SQLException, IOException {
        String sql = """
            SELECT source_code
            FROM task_answer_file af
            JOIN task_m tm ON tm.task_id = af.task_id
            WHERE af.task_id = ?
              AND tm.is_deleted = FALSE
            ORDER BY answer_file_id
            LIMIT 1
            """;
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, taskId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String sourceCode = result.getString("source_code");
                    if (sourceCode != null && !sourceCode.isBlank()) {
                        return sourceCode;
                    }
                }
            }
        }
        return java.nio.file.Files.readString(
                java.nio.file.Path.of(answerPath), StandardCharsets.UTF_8);
    }

    private Long loadLatestTestcaseSetId(int taskId) throws SQLException {
        String sql = """
            SELECT ts.testcase_set_id
            FROM task_testcase_set ts
            JOIN task_answer_file af
                ON af.answer_file_id = ts.answer_file_id
            WHERE af.task_id = ?
            ORDER BY ts.version DESC, ts.testcase_set_id DESC
            LIMIT 1
            """;
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, taskId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong("testcase_set_id") : null;
            }
        }
    }

    private List<StoredTestcase> loadTestcases(int taskId, Long testcaseSetId)
            throws SQLException, IOException {
        List<StoredTestcase> testcases = new ArrayList<>();
        String sql = """
            SELECT tc.args::text AS args, tc.stdin, tc.expected_output
            FROM task_testcase tc
            JOIN task_answer_file af
                ON af.answer_file_id = tc.answer_file_id
            WHERE af.task_id = ?
              AND (
                  tc.testcase_set_id = CAST(? AS BIGINT)
                  OR (
                      CAST(? AS BIGINT) IS NULL
                      AND tc.testcase_set_id IS NULL
                  )
              )
            ORDER BY tc.sort_order
            """;

        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, taskId);
            statement.setObject(2, testcaseSetId);
            statement.setObject(3, testcaseSetId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    List<String> arguments = objectMapper.readValue(
                            rows.getString("args"),
                            new TypeReference<List<String>>() {
                            });
                    testcases.add(new StoredTestcase(
                            arguments,
                            rows.getString("stdin"),
                            rows.getString("expected_output")));
                }
            }
        }
        return testcases;
    }

    private record StoredTestcase(
            List<String> args,
            String stdin,
            String expectedOutput) {
    }


    public void DB_Select(String Path,String Ans_Path) {
        List<Map<String,Object>> stu_ans = Selecty(Path);
        List<Map<String,Object>> ans = Selecty(Ans_Path);

        System.out.println("生徒側の回答：" + stu_ans);
        System.out.println("-------------------------");
        System.out.println("模範解答：" + ans);

        boolean ok = stu_ans != null && stu_ans.equals(ans);

        System.out.println(ok ? "正解！" : "不正解！");

        try{
            String sql = java.nio.file.Files.readString(java.nio.file.Path.of(Path));
            akino(sql,stu_ans.toString(),ok);
        }catch (IOException e){
            e.printStackTrace();
        }
    }


    public void DB_Insert(String Path,String Ans_Path){

    System.out.println("DB_Insert開始");

    List<Map<String, Object>> stu_ans =
        Mutationy(Path, "user_m", true);

    System.out.println("生徒側Mutationy終了：" + stu_ans);

    List<Map<String, Object>> ans =
        Mutationy(Ans_Path, "user_m", true);

    System.out.println("模範側Mutationy終了：" + ans);

    System.out.println("生徒側の回答：" + stu_ans);
    System.out.println("-------------------------");
    System.out.println("模範解答：" + ans);

    boolean ok = stu_ans != null && stu_ans.equals(ans);

    System.out.println(ok ? "正解！" : "不正解！");

    try{
        String sql = java.nio.file.Files.readString(
            java.nio.file.Path.of(Path)
        );
        akino(sql,stu_ans.toString(),ok);
    }catch (IOException e){
        e.printStackTrace();
    }
}

    public void DB_Delete(String Path,String Ans_Path) throws IOException {
        List<Map<String, Object>>stu_ans = Mutationy(Path, "user_d", false);
        List<Map<String, Object>>ans = Mutationy(Ans_Path, "user_d", false);


        System.out.println("生徒側の回答：" + stu_ans);
        System.out.println("-------------------------");
        System.out.println("模範解答：" + ans);

        boolean ok = stu_ans != null && stu_ans.equals(ans);

        System.out.println(ok ? "正解！" : "不正解！");

        try{
            String sql = java.nio.file.Files.readString(java.nio.file.Path.of(Path));
            akino(sql,stu_ans.toString(),ok);
        }catch (IOException e){
            e.printStackTrace();
        }
    }
    


    public List<Map<String, Object>> Selecty(String Path) {
        
        String sql = "";

        try{
            sql = java.nio.file.Files.readString(
                java.nio.file.Path.of(Path),
                StandardCharsets.UTF_8
            );
        }catch(IOException e){
            e.printStackTrace();
            return new ArrayList<>();
        }

        String stu_ans = "";

        try(Connection conn = dataSource.getConnection();
    
            Statement stmt = conn.createStatement();
        
            ResultSet rs = stmt.executeQuery(sql)
        ){
                return ResultTable(rs);

            }catch(SQLException e){
                e.printStackTrace();
                return new ArrayList<>();
            }
    }



    public List<Map<String, Object>> CompareTable(
        List<Map<String, Object>> before,
        List<Map<String, Object>> after,
        boolean insert) {

    List<Map<String, Object>> difference =
            new ArrayList<>(insert ? after : before);

    List<Map<String, Object>> comparison =
            insert ? before : after;

    for (Map<String, Object> row : comparison) {
        difference.remove(row);
    }

    return difference;
    }


    public List<Map<String, Object>> Mutationy(
        
        String Path,
        String tableName,
        boolean insert) {

    List<Map<String, Object>> result = new ArrayList<>();
    System.out.println("Mutationy開始：" + Path);

    // テーブル名の簡易チェック
    if (!tableName.matches(
        "[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)?")) {
        throw new IllegalArgumentException("不正なテーブル名です");
    }

    try {
        String sql = java.nio.file.Files.readString(
            java.nio.file.Path.of(Path),
            StandardCharsets.UTF_8
        );

        try (Connection conn = dataSource.getConnection()) {

            conn.setAutoCommit(false);
            

            try {
                // 実行前のデータ
                List<Map<String, Object>> before;
                

                try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery(
                         "SELECT * FROM " + tableName)) {

                    before = ResultTable(rs);
                    System.out.println("実行前：" + before.size() + "件");
                }

                // INSERT・DELETE実行
                try (Statement stmt = conn.createStatement()) {
                    int count = stmt.executeUpdate(sql);
                    System.out.println("INSERT実行件数：" + count);
                }

                // 実行後のデータ
                List<Map<String, Object>> after;

                try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery(
                         "SELECT * FROM " + tableName)) {
                    after = ResultTable(rs);
                    System.out.println("実行後：" + after.size() + "件");
                }

                // 差分を取得

                result = CompareTable(before, after, insert);
                System.out.println("差分：" + result);

            } finally {
                // DBを実行前の状態に戻す
                conn.rollback();
            }
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return result;
}
    
    public void Java(String path, String answerPath) {
        compareWithoutTestcases(path, answerPath, ".java");
    }

    public void Python(String path, String answerPath) {
        compareWithoutTestcases(path, answerPath, ".py");
    }

    private void compareWithoutTestcases(
            String path,
            String answerPath,
            String extension) {
        try {
            String studentSource = java.nio.file.Files.readString(
                    java.nio.file.Path.of(path), StandardCharsets.UTF_8);
            String answerSource = java.nio.file.Files.readString(
                    java.nio.file.Path.of(answerPath), StandardCharsets.UTF_8);
            String studentOutput = programExecutionService.execute(
                    studentSource, extension, List.of(), "");
            String answerOutput = programExecutionService.execute(
                    answerSource, extension, List.of(), "");
            boolean correct = answerOutput.equals(studentOutput);
            akino(studentSource, studentOutput, correct);
            System.out.println(correct ? "正解！！" : "不正解！！");
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            akino("", "プログラムの判定に失敗しました: " + e.getMessage(), false);
        }
    }
    
    }
    
    



