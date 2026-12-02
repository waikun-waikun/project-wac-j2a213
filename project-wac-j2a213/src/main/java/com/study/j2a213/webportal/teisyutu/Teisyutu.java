package com.study.j2a213.webportal.teisyutu;
import java.io.File;
import java.io.IOException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class Teisyutu {


// 保存先フォルダのパス
private static final String UPLOAD_DIR = "P:/2026_J2/ゼミ用/";
@GetMapping("/")
@ResponseBody
    public String index() {
    // return "forward:/sample01.html";
        return "<!doctype html>"
        + "<html lang=\"ja\">"
        + "<head><meta charset=\"UTF-8\" /><title>ファイルアップロード</title></head>"
        + "<body>"
        + "<h2>ファイルを選択してアップロードしてください</h2>"
        + "<form action=\"http://localhost:8080/upload\" method=\"post\" enctype=\"multipart/form-data\">"
        + "  <input type=\"file\" name=\"uploadFile\" /><br /><br />"
        + "  <button type=\"submit\">送信する</button>"
        + "</form>"
        + "</body>"
        + "</html>";
    }

    @PostMapping("/upload")
    @ResponseBody
    public String handleFileUpload(@RequestParam("uploadFile") MultipartFile file) {
        if (!file.isEmpty()) {
            try {
            //サーバーに保存
                File dest = new File(UPLOAD_DIR + file.getOriginalFilename());
                file.transferTo(dest);

                System.out.println("保存成功: " + file.getOriginalFilename());
                } catch (IOException e) {
                e.printStackTrace();
                return "error";
                }
            }

        return "success";
        // return "error"; 
    }
}
