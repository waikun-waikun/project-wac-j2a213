
package com.study.j2a213.webportal.Judge;

import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public class akino {

    public static void main(String[] args) {

        // DB接続設定
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource();

        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl("jdbc:postgresql://localhost:5432/postgres");
        dataSource.setUsername("postgres");
        dataSource.setPassword("postgres");

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        // ダミーデータをArrayListに格納
        ArrayList<Map<String, Object>> dummyData = new ArrayList<>();

        Map<String, Object> data1 = new HashMap<>();
        data1.put("id", 1);
        data1.put("name", "田中");
        data1.put("class", "J2A1");
        dummyData.add(data1);

        Map<String, Object> data2 = new HashMap<>();
        data2.put("id", 2);
        data2.put("name", "佐藤");
        data2.put("class", "J2A2");
        dummyData.add(data2);

        Map<String, Object> data3 = new HashMap<>();
        data3.put("id", 3);
        data3.put("name", "鈴木");
        data3.put("class", "J2A1");
        dummyData.add(data3);

        // UPDATE文
        String sql = """
            UPDATE task_testcase
            SET expected_output = ?
            WHERE answer_file_id = 1
            AND testcase_set_id = (
                SELECT testcase_set_id
                FROM task_testcase_set
                WHERE answer_file_id = 1
                AND version = 1
            )
            AND sort_order = ?
            """;

        // ArrayListの内容をDBに反映
        for (int i = 0; i < dummyData.size(); i++) {

            // Mapの内容を文字列に変換
            Map<String, Object> data = dummyData.get(i);

            String output =
                    "[{id=" + data.get("id")
                    + ", name=" + data.get("name")
                    + ", class=" + data.get("class")
                    + "}]";

            int count = jdbcTemplate.update(
                    sql,
                    output,
                    i + 1
            );

            System.out.println(
                    (i + 1) + "件目：" + count + "件更新"
            );

            System.out.println("更新内容：" + output);
        }

        System.out.println("ダミーデータ更新完了");
    }
}
