package com.study.j2a213.webportal.Judge;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;

import org.springframework.stereotype.Service;

@Service 
public class Judge {
    Connection conn = null;
    

    final String url = "jdbc:postgresql://127.0.0.1:5432/postgres";        
    final String user = "postgres";
    final String password = "postgres";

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
            }
            System.out.println(ex);
            if(ex.equals(".java")){
                System.out.println("Javaだにょーん");
            }else if(ex.equals(".py")){
                System.out.println("Pythonだにょーん");
                Python(Path,Ans_Dir);
            }else if(ex.equals(".sql")){

            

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
        String stu_ans = Selecty(Path);
        String ans = Selecty(Ans_Path);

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
    


    public String Selecty(String Path) {
        Connection con = null;
        Statement stmt = null;
        ResultSet rs = null;
        String s = "";
        String stu_ans = "";
        String col = "";

        // SQL文のインポート
        try {
            File file = new File(Path);
            if (file.exists()) {

                FileReader filereader = new FileReader(file);

                int data;
                while ((data = filereader.read()) != -1) {
                    s += (char) data;
                }
                System.out.println();
                System.out.println();
                filereader.close();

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

            conn.setAutoCommit(false);

            stmt = conn.createStatement();
            rs = stmt.executeQuery(s);
            while (rs.next()) {
                try {
                    for (int y = 1;; y++) {
                        col = rs.getString(y);
                        stu_ans += col;
                    }
                } catch (Exception A) {

                }

            }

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
            return (stu_ans);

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
    
            if(ans.equals(Stu_ans)){
                System.out.println("正解！！");
            }else{
                System.out.println("不正解！！");
            }
        }
    
    
    
        public static String HAHAHA (String Path){
            try{
                System.out.println(System.getProperty("user.dir"));
                ProcessBuilder pd = new ProcessBuilder("C:\\Users\\s20252049\\AppData\\Local\\Python\\pythoncore-3.14-64\\python.exe","-X","utf8", Path);
                // Python側のエラーも受け取る
                pd.redirectErrorStream(true);
    
    
                Process process = pd.start();
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
    
                StringBuilder result = new StringBuilder();
                String line;
                String pythonOutput = "";
    
                while((line = reader.readLine()) != null){
                    System.out.println("Python:" + line);
                    pythonOutput = line;
                }
                process.waitFor();
    
                int resul = process.waitFor();
                System.out.println("終了コード" + resul);
    
    
                
                
    
                return pythonOutput;
            }catch(Exception e){
                System.out.println("バグったよ");
                e.printStackTrace();
                return Path;
            }
    
    
        }
    
    }
    
    



