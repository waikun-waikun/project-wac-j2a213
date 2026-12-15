package com.study.j2a213.webportal.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@CrossOrigin(origins = "http://127.0.0.1:5501")
public class SettingController {

    @GetMapping("/Setting")
    public String index() {
        return "Setting";
    }

    @GetMapping("/testcase.html")
    public String testcase() {
        return "testcase";
    }

    @PostMapping("/Setting/upload")
    @ResponseBody
    public String handleLegacyFileUpload() {
        return "単一ファイルのアップロードは終了しました。年度/クラスID/解答 のフォルダーを課題設定画面からアップロードしてください。";
    }
}
