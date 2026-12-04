package com.study.j2a213.webportal.Judge;

import java.io.*;
import java.sql.*;
import org.springframework.stereotype.Service;

@Service 
public class Judge {
    public void Judge(String Path,String Ans_Dir){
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
            //ここで各メソッドへの仕分けをするよ
            System.out.println("DB_id：" + DB_id);
            if(DB_id.toUpperCase().equals("SELECT")){
                DB_Select(Path,Ans_Dir);
            }else if(DB_id.toUpperCase().equals("INSERT")){
                DB_Insert(Path,Ans_Dir);
            }else{
                System.out.println("知らんSQL文らしい");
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
        if(stu_ans == null ){
            System.out.println("生徒の出力結果がnullです。処理を中断します。");
        }else if (stu_ans.equals(ans)) {
            System.out.println("正解！");
        } else {
            System.out.println("不正解！");
        }
    }

    public void DB_Insert(String Path,String Ans_Path){
        String stu_ans = Inserty(Path);
        String ans = Inserty(Ans_Path);
        System.out.println("生徒側の回答：" + stu_ans);
        System.out.println("模範解答：" + ans);
        if (stu_ans.equals(ans)) {
            System.out.println("正解！");
        } else {
            System.out.println("不正解！");
        }
    }



    public static String Selecty(String Path) {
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



    public static String Inserty(String Path) {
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
            rs = stmt.executeQuery("select * from user_m");
            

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
}


