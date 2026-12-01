package com.study.j2a213.webportal.zip;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.core.JsonProcessingException;

@Controller
public class ZipController {
  // 住所検索の業務ロジッククラス
  @Autowired
  private ZipService zipService;

  // return 住所検索画面へのパス

  @GetMapping("/zip")
  public String getZip() {
    return "zip/input";
  }

  // 住所検索を行い、結果画面を表示します。

  @PostMapping("/zip")
  public String postZipcode(@RequestParam(name = "zipcode") String zipcode, Model model) {
    try {
      ZipData zipData = zipService.execute(zipcode);
      model.addAttribute("results", zipData);
      return "zip/result";

    } catch (RestClientException | JsonProcessingException e) {
      e.printStackTrace();
      model.addAttribute("errorMessage", "郵便番号検索に失敗しました。");
      return "zip/input";
    }
  }

}
