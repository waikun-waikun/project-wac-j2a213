package com.study.j2a213.webportal.bean;

public record UserData(
        // ユーザーID（メールアドレス）：主キー、必須入力、学籍番号
        String user_id,

        // パスワード：必須入力、長さ100まで
        String password,

        // ユーザー名：必須入力
        String user_name,

        // メールアドレス：必須入力
        String email,

        // 権限：管理者："ADMIN"、教師："TEACHER"、生徒："STUDENT"
        String role,

        // アカウント有効性：有効：true、無効：false
        boolean enabled) {
}