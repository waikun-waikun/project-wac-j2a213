package com.study.j2a213.webportal.controller;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.study.j2a213.webportal.Judge.Judge;


@Controller
@CrossOrigin(origins = "http://127.0.0.1:5501")
public class Teisyutu {
    @Autowired
    private Judge judge;

    @Autowired
    private JdbcTemplate jdbcTemplate; 



// 保存先フォルダのパス
private static final String UPLOAD_DIR = "P:/2026_J2/ゼミYY/";
private static final String ANS_DIR = "P:/2026_J2/ゼミYY/解答/";
@GetMapping("/teisyutu")
@ResponseBody
    public String index() {
    // return "forward:/sample01.html";
        return "teisyutu";
    }

    @PostMapping("/upload")
    @ResponseBody
    public String handleFileUpload(@RequestParam("uploadFile") MultipartFile file) {
        String front = "";
        String back = "";
        boolean frag = true;

        if (!file.isEmpty()) {
            try {
                String fileName = new File(UPLOAD_DIR + file.getOriginalFilename()).getName();

                int data;
                for(int i = 0; i < fileName.length(); i++) {
                    char ch = fileName.charAt(i);
                    if(frag && ch != '.'){
                        front = front + (char)ch;
                    }else{
                        back = back + (char)ch;
                        frag = false;
                    }
                    System.out.print((char) ch);
                }
                System.out.println(front + back);
                System.out.println("--------------");
                String Ans_Dir = ANS_DIR + front + "_ans" + back;
                System.out.println(Ans_Dir);
                File ansFile = new File(Ans_Dir);

                if(!Files.isRegularFile(Path.of(Ans_Dir))){
                    System.out.println("解答ファイルが見つかりませんでした。");
                    return "解答ファイルが見つかりませんでした";
                }else{
                    //サーバーに保存
                    File dest = new File(UPLOAD_DIR + file.getOriginalFilename());
                    file.transferTo(dest);

                    System.out.println("保存成功: " + file.getOriginalFilename());
                    File fi = new File(UPLOAD_DIR + file.getOriginalFilename());
                
                    FileReader filereader = new FileReader(fi);
                    

                    judge.Judge(UPLOAD_DIR + file.getOriginalFilename(),Ans_Dir,back);
                }


                } catch (IOException e) {
                e.printStackTrace();
                return "error";
                }
            }

        return "success";
        // return "error"; 
    }

    @GetMapping("/studentResult.html")
    public String studentResult() {
        return "studentResult";
    }

    @GetMapping("/teisyutu.html")
    public String teisyutuHtml(@RequestParam(name = "mode", required = false) String mode) {
        return "teisyutu";
    }
}

