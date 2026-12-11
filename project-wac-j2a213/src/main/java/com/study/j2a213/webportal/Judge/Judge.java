package com.study.j2a213.webportal.Judge;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

import org.springframework.stereotype.Service;

import com.study.j2a213.webportal.service.LoginService;

@Service 
public class Judge {
    //DBの出力結果を表形式に丸めるか、Map形式で出すか考えたまま終わったよ
    private final DataSource dataSource;

private final LoginService loginService;

public Judge(DataSource dataSource, LoginService loginService) {
    this.dataSource = dataSource;
    this.loginService = loginService;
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



    public void akino(String text,String Result,boolean ok){
        String SQL = ("INSERT INTO task_k (user_id,task_id,submitted_at,result,text,kekka)" + "VALUES (?,?,now(),?,?,?)");

        try (Connection c = dataSource.getConnection();
            PreparedStatement ps = c.prepareStatement(SQL)){
            System.out.println("秋野メソッド開始");
            LoginService log = new LoginService();

            ps.setString(1, loginService.getLoginUserId());
            ps.setInt(2, 5);
            ps.setBoolean(3, ok);
            ps.setString(4,text);
            ps.setString(5,Result);
            ps.executeUpdate();
        }catch (SQLException e){
            System.out.println("うゆうゆチャンネル");
            e.printStackTrace();
        }
    }
    

    public void Judge(String Path,String Ans_Dir,String ex){
        System.out.println("Judgeメソッド開始");
System.out.println("Path：" + Path);
System.out.println("Ans_Dir：" + Ans_Dir);
System.out.println("ex：" + ex);
        File file = new File(Path);
        String DB_id = ""; //DBが何文なのかを識別するために使うよ

        System.out.println("確認する場所：" + file.getAbsolutePath());
        System.out.println("ファイルの存在：" + file.exists());

        try {
            if (file.exists()) {

            }
            System.out.println(ex);
            if(ex.equals(".java")){
                System.out.println("Javaだにょーん");
                akino(java.nio.file.Files.readString(java.nio.file.Path.of(Path)),"がち適当",true);
            }else if(ex.equals(".py")){
                System.out.println("Pythonだにょーん");
                Python(Path,Ans_Dir);
            }else if(ex.equals(".sql")){
                System.out.println("SQLだにょーん");
                
                FileReader filereader = new FileReader(file);

                int data;
                while(true){
                    while ((data = filereader.read()) != ' ') {
                        
                        DB_id += (char)data;
                    }
                    if(!(DB_id.equals(""))){
                        break;
                    }
                }

            

            //ここで各メソッドへの仕分けをするよ
            System.out.println("DB_id：" + DB_id);
            if(DB_id.toUpperCase().equals("SELECT")){
                DB_Select(Path,Ans_Dir);
            }else if(DB_id.toUpperCase().equals("INSERT")){
                DB_Insert(Path,Ans_Dir);
            }else if(DB_id.toUpperCase().equals("DELETE")){
                DB_Delete(Path,Ans_Dir);
            }else{
                System.out.println("知らんSQL文らしい");
            }
        }else{
            System.out.println("なんでもないらしい");
        }

        } catch (IOException e) {
            e.printStackTrace();
    }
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
    
        public void Python(String Path,String Ans_Dir){
            String ans = HAHAHA(Ans_Dir);
            String Stu_ans = HAHAHA(Path);
            try{
                akino(java.nio.file.Files.readString(java.nio.file.Path.of(Path)),ans,Stu_ans.equals(ans));
            }catch(IOException e){
                System.out.println("ほんまかチャンネル");            
            }
                System.out.println("生徒側の回答：" + Stu_ans);
            System.out.println("模範解答：" + ans);
    
            if(ans.equals(Stu_ans)){
                System.out.println("正解！！");
            }else{
                System.out.println("不正解！！");
            }
        }
    
    
    
        public static String HAHAHA (String Path){
            try{
        
                ProcessBuilder pd = new ProcessBuilder("C:\\Users\\s20252049\\AppData\\Local\\Python\\pythoncore-3.14-64\\python.exe","-X","utf8", Path);
                // Python側のエラーも受け取る
                pd.redirectErrorStream(true);
                Process process = pd.start();

                String output;
                try(BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))){
                
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null){
                        sb.append(line).append('\n');
                    }
                    output = sb.toString();
                };
    
                int resul = process.waitFor();
                System.out.println("終了コード" + resul);
    
    
                
                
                
                return output.strip();
            }catch(Exception e){
                System.out.println("バグったよ");
                e.printStackTrace();
                return Path;
            }
    
    
        }
    
    }
    
    



