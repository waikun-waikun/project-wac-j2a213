package com.study.j2a213.webportal.teisyutu;
import java.io.File;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.study.j2a213.webportal.Judge.Judge;


@Controller
public class Teisyutu {
    @Autowired
    private Judge judge;


// 保存先フォルダのパス
private static final String UPLOAD_DIR = "P:/2026_J2/ゼミ用/";
@GetMapping("/teisyutu")
@ResponseBody
    public String index() {
    // return "forward:/sample01.html";
        return "teisyutu";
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

                judge.Judge();
                } catch (IOException e) {
                e.printStackTrace();
                return "error";
                }
            }

        return "success";
        // return "error"; 
    }
}
