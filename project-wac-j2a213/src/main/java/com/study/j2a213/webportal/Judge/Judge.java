package com.study.j2a213.webportal.Judge;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

@Service 
public class Judge {
    //DBの出力結果を表形式に丸めるか、Map形式で出すか考えたまま終わったよ
    Connection conn = null;
    

    final String url = "jdbc:postgresql://127.0.0.1:5432/postgres";        
    final String user = "postgres";
    final String password = "postgres";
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

    for (int i = 0; i < text.length(); i++) {

        char c = text.charAt(i);

        if (c >= 0x0000 && c <= 0x00FF) {
            width += 1;
        } else {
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
                : value.toString();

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
            : value.toString();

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

    return sb.toString();
}



    public void akino(String text,String Result,boolean ok){
        String SQL = ("INSERT INTO task_k (user_id,task_id,submitted_at,result,text,kekka)" + "VALUES (?,?,now(),?,?,?)");

        try (Connection c = DriverManager.getConnection(url,user,password);
            PreparedStatement ps = c.prepareStatement(SQL)){
            ps.setString(1, "s00000001");
            ps.setInt(2, 5);
            ps.setBoolean(3, ok);
            ps.setString(4,text);
            ps.setString(5,Result);
            ps.executeUpdate();
        }catch (SQLException e){
            e.printStackTrace();
        }
    }
    

    public void Judge(String Path,String Ans_Dir,String ex){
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
        String stu_ans = Inserty(Path);
        String ans = Inserty(Ans_Path);

        System.out.println("生徒側の回答：" + stu_ans);
        System.out.println("-------------------------");
        System.out.println("模範解答：" + ans);

        boolean ok = stu_ans != null && stu_ans.equals(ans);

        System.out.println(ok ? "正解！" : "不正解！");

        try{
            String sql = java.nio.file.Files.readString(java.nio.file.Path.of(Path));
            akino(sql,stu_ans,ok);
        }catch (IOException e){
            e.printStackTrace();
        }
    }

    public void DB_Delete(String Path,String Ans_Path) throws IOException {
        String stu_ans = Delety(Path);
        String ans = Delety(Ans_Path);

        System.out.println("生徒側の回答：" + stu_ans);
        System.out.println("-------------------------");
        System.out.println("模範解答：" + ans);

        boolean ok = stu_ans != null && stu_ans.equals(ans);

        System.out.println(ok ? "正解！" : "不正解！");

        try{
            String sql = java.nio.file.Files.readString(java.nio.file.Path.of(Path));
            akino(sql,stu_ans,ok);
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

        try(Connection conn = DriverManager.getConnection(url,user,password);
    
            Statement stmt = conn.createStatement();
        
            ResultSet rs = stmt.executeQuery(sql)
        ){
                return ResultTable(rs);

            }catch(SQLException e){
                e.printStackTrace();
                return new ArrayList<>();
            }
    }



    public String Inserty(String Path) {
        Connection con = null;
        Statement stmt = null;
        ResultSet rs = null;
        String s = "";
        String stu_ans = "";
        String st_ans = "";
        String col = "";

        // SQL文のインポート
        try {
            File file = new File(Path);
            if (file.exists()) {

                FileReader filereader = new FileReader(file);

                int data;
                while ((data = filereader.read()) != -1) {
                    System.out.print((char) data);
                    s += (char) data;
                }

                System.out.println();
                filereader.close();
                System.out.println();

            } else {
                System.out.println("ファイルは存在しません");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        Connection conn = null;

        String url = "jdbc:postgresql://127.0.0.1:5432/postgres";
        String user = "postgres";
        String password = "postgres";

        try {

            conn = DriverManager.getConnection(url, user, password);
            stmt = conn.createStatement();
            rs = stmt.executeQuery("select * from user_d");
            

            PreparedStatement preStatement = conn.prepareStatement(s);
            while (rs.next()) {
                try {
                    for (int y = 1;; y++) {
                        col = rs.getString(y);
                        stu_ans += col;
                    }
                } catch (Exception A) {

                }

            }
            conn.setAutoCommit(false);
            PreparedStatement ps = conn.prepareStatement(s);
            ps.executeUpdate();
            rs = stmt.executeQuery("select * from user_m");
            
            while (rs.next()) {
                try {
                    for (int y = 1;; y++) {
                        col = rs.getString(y);
                        st_ans += col;
                    }
                } catch (Exception A) {
                    System.out.println("はにゃはにゃチャンネル");
                }

            }
            conn.rollback();
            rs.close();
            stmt.close();
            System.out.println();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (conn != null) {
                    conn.close();
                }
            } catch (SQLException e) {
                System.out.println(e);
            }
            return (st_ans.replace(stu_ans,""));

        }
    }

    public String Delety(String Path){
        Connection con = null;
        Statement stmt = null;
        ResultSet rs = null;
        String s = "";
        String col = "";
        ArrayList<String> A = new ArrayList<>();
        ArrayList<String> B = new ArrayList<>();

        // SQL文のインポート
        try {
            File file = new File(Path);
            if (file.exists()) {

                FileReader filereader = new FileReader(file);

                int data;
                while ((data = filereader.read()) != -1) {
                    System.out.print((char) data);
                    s += (char) data;
                }

                System.out.println();
                filereader.close();
                System.out.println();

            } else {
                System.out.println("ファイルは存在しません");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        Connection conn = null;

        String url = "jdbc:postgresql://127.0.0.1:5432/postgres";
        String user = "postgres";
        String password = "postgres";

        try {

            conn = DriverManager.getConnection(url, user, password);
            stmt = conn.createStatement();
            rs = stmt.executeQuery("select * from user_d");
            

            
            while (rs.next()) {
                String stu_ans = "";
                try {
                    
                    for (int y = 1;; y++) {
                        col = rs.getString(y);
                        stu_ans += col;
                    }
                    
                } catch (Exception C) {
                    A.add(stu_ans);
                }

            }

            conn.setAutoCommit(false);
            PreparedStatement ps = conn.prepareStatement(s);
            ps.executeUpdate();
            rs = stmt.executeQuery("select * from user_d");

            while (rs.next()) {
                String st_ans = "";
                try {
                    
                    for (int y = 1;; y++) {
                        col = rs.getString(y);
                        st_ans += col;
                    }
                    
                } catch (Exception Z) {
                    B.add(st_ans);
                }

            }
            A.removeAll(B);
            conn.rollback();

            rs.close();
            stmt.close();
            System.out.println();
            String k = String.join("",A);
            return (k);
        } catch (SQLException e) {
            e.printStackTrace();String k = String.join("",A);
            System.out.println(k);
            return (k);
        } finally {
            try {
                if (conn != null) {
                    conn.close();
                    
                }
            } catch (SQLException e) {
                System.out.println(e);
                e.printStackTrace();
                String k = String.join("",A);
            System.out.println(k);
            return (k);
            }
            

        }
    }
    
        public void Python(String Path,String Ans_Dir){
            String ans = HAHAHA(Path);
            String Stu_ans = HAHAHA(Ans_Dir);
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
    
    



