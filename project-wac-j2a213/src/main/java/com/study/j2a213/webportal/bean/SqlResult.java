package com.study.j2a213.webportal.bean;

import java.sql.*;
import java.util.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public record SqlResult(List<String> columns, List<List<String>> rows) {

    /** ResultSet から作る(列数は getColumnCount で取る) */
    public static SqlResult from(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();

        List<String> cols = new ArrayList<>();
        for (int i = 1; i <= n; i++) cols.add(md.getColumnLabel(i));

        List<List<String>> rows = new ArrayList<>();
        while (rs.next()) {
            List<String> row = new ArrayList<>();
            for (int i = 1; i <= n; i++) row.add(rs.getString(i));  // NULLはnullのまま
            rows.add(row);
        }
        return new SqlResult(cols, rows);
    }

    /** 行の順序を無視して比較したい時用 */
    public boolean sameIgnoringRowOrder(SqlResult other) {
        if (other == null || !columns.equals(other.columns)) return false;
        List<String> a = rows.stream().map(Object::toString).sorted().toList();
        List<String> b = other.rows.stream().map(Object::toString).sorted().toList();
        return a.equals(b);
    }

    /** DB保存・API返却用 */
    public String toJson() {
        try {
            return new ObjectMapper().writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** ログやテキスト表示用の表 */
    public String toTextTable() {
        int n = columns.size();
        int[] w = new int[n];
        for (int i = 0; i < n; i++) w[i] = width(columns.get(i));
        for (List<String> r : rows)
            for (int i = 0; i < n; i++) w[i] = Math.max(w[i], width(cell(r.get(i))));

        StringBuilder sb = new StringBuilder();
        appendRow(sb, columns, w);
        for (int i = 0; i < n; i++) sb.append(i == 0 ? "" : "-+-").append("-".repeat(w[i]));
        sb.append('\n');
        for (List<String> r : rows) appendRow(sb, r, w);
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, List<String> r, int[] w) {
        for (int i = 0; i < w.length; i++) {
            String s = cell(r.get(i));
            sb.append(i == 0 ? "" : " | ").append(s)
            .append(" ".repeat(w[i] - width(s)));
        }
        sb.append('\n');
    }

    private static String cell(String s) { return s == null ? "NULL" : s; }

    /** 全角は幅2として数える(日本語の列ずれ対策) */
    private static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += (c > 0xFF && !(c >= 0xFF61 && c <= 0xFF9F)) ? 2 : 1;
        return w;
    }
}