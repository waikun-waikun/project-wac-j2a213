package com.study.j2a213.webportal.task;

import java.sql.Date;

public record TaskData(
        /** タスクID：主キー、SQLにて自動採番 */
        int id,

        /** ユーザーID（メールアドレス）：Userテーブルの主キーと紐づく、路銀情報から取得 */
        String userId,

        /** 件名：必須入力 */
        String title,

        /** 期限日：必須入力 */
        Date limitday,

        /** 完了フラグ：デフォルト値は、false（未完了） */
        boolean isComplete) {

}
