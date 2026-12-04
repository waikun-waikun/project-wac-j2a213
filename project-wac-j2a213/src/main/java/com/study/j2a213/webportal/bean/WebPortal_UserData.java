package com.study.j2a213.webportal.bean;

public record WebPortal_UserData(
    // ユーザーID（メールアドレス）：主キー、必須入力、メールアドレス形式
    String user_id,

    // パスワード：必須入力、長さ4から100まで、半角数字のみ
    String password,

    // ユーザー名：必須入力
    String userName,

    // 権限：管理："ROLE_ADMIN"、上位："ROLE_TOP"、一般："ROLE_GENERAL"
    String role,

    // アカウント有効性：有効：true、無効：false
    boolean enabled) {

}
