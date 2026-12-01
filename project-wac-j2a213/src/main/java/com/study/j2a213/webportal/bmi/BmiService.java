package com.study.j2a213.webportal.bmi;

import org.springframework.stereotype.Service;

@Service
public class BmiService {

  public boolean validate(String height, String weight) {
    try {
      double h = Double.parseDouble(height);
      double w = Double.parseDouble(weight);
      if (!(h >= 30 && h <= 250)) {
        System.out.println("身長が適切ではありません");
        return false;
      }
      if (!(w >= 5 && w <= 200)) {
        System.out.println("体重が適切ではありません");
        return false;
      }
      return true;
    } catch (Exception e) {
      System.out.println("数字以外が入力されました。またはnullです。");
      return false;
    }

  }

  public BmiData execute(String height, String weight) {

    // 計算結果を格納
    String ans = calc(height, weight);
    // コメントを格納
    String comment = judge(ans);

    // 画像パスを格納
    String img = img(ans);

    BmiData entity = new BmiData(ans, img, comment);

    return entity;
  }

  private String img(String ans) {
    double i = Double.parseDouble(ans);
    if (i <= 18.49) {
      return "\\img\\bmi\\gari.png";
    } else if (i <= 24.99) {
      return "\\img\\bmi\\normal.png";
    } else {
      return "\\img\\bmi\\puni.png";
    }
  }

  private String judge(String bm) {
    double bmi = Double.parseDouble(bm);
    if (bmi < 16) {
      return "痩せすぎ";
    } else if (bmi <= 16.99) {
      return "痩せ";
    } else if (bmi <= 18.49) {
      return "痩せ気味";
    } else if (bmi <= 24.99) {
      return "普通";
    } else if (bmi <= 29.99) {
      return "前肥満";
    } else if (bmi <= 34.99) {
      return "肥満(1度)";
    } else if (bmi <= 39.99) {
      return "肥満(2度)";
    } else {
      return "肥満(3度)";
    }
  }

  private String calc(String height, String weight) {
    // 身長をセンチメートルからメートルへ変換
    double m = Double.parseDouble(height) / 100;
    // BMIを計算
    double bmi = Double.parseDouble(weight) / (m * m);
    // 文字列形式で返す
    String ans = String.format("%.3f", bmi);

    return ans;
  }

}
