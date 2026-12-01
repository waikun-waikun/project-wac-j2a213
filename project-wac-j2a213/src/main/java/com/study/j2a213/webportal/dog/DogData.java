package com.study.j2a213.webportal.dog;

public record DogData(
    // ワンちゃんの画像のURL
    String message,

    // APIの結果ステータス
    String status,

    // 処理失敗時のエラーメッセージ

    String errorMassege) {
  public DogData withErrorMessage(String newErrorMessage) {
    return new DogData(this.message, this.status, newErrorMessage);
  }

}
