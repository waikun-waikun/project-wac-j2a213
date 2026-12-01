package com.study.j2a213.webportal.zip;

import java.util.List;

public record ZipData(
    // ステータス
    String status,

    // メッセージ
    String message,

    // 郵便番号のリスト
    List<Results> results,

    // エラーメッセージ(表示用)
    String errorMessage) {

  public record Results(
      // 郵便番号
      String zipcode,

      // 都道府県コード
      String prefcode,

      // 都道府県
      String address1,

      // 市長区村名
      String address2,

      // 町域名
      String address3,

      // 都道府県名カナ
      String kana1,

      // 市長区村名カナ
      String kana2,

      // 町域名カナ
      String kana3

  ) {
  }
}
