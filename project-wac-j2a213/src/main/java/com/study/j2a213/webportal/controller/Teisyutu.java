package com.study.j2a213.webportal.controller;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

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

import jakarta.servlet.http.HttpSession;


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
    public String handleFileUpload(@RequestParam("uploadFile") MultipartFile file,
                                   HttpSession session
    ) {
        String studentIdString = (String) session.getAttribute("userId");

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
                    //年度、クラス、出席番号を取得する
                    Map<String,Object> student = jdbcTemplate.queryForMap(
                        "SELECT nendo,class_id,syusseki FROM user_d WHERE user_id = ?", studentIdString);
                    String nendo = student.get("nendo").toString();
                    String class_id = student.get("class_id").toString();
                    int syusseki = ((Number) student.get("syusseki")).intValue();
                    
                    //科目とtask_idを取得する
                    String kamokuKey = back.equals(".java") ? "Java" : back.equals(".py") ? "Python" : "SQL";
                    Map<String, Object> task = jdbcTemplate.queryForMap(
                        "SELECT task_id, kamoku FROM task_m WHERE kadai_name = ? AND kamoku = ? LIMIT 1", front,kamokuKey);
                    int taskId = ((Number) task.get("task_id")).intValue();
                    String kamoku = task.get("kamoku").toString();

                    //提出回数を取得する
                    Integer count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM task_k_latest WHERE user_id = ? AND task_id = ?",
                        Integer.class, studentIdString, taskId);
                    int submitCount = (count != null ? count : 0) + 1;

                    String newFileName = String.format("%02d_%d_%s",syusseki,submitCount,fileName);
                    String savePath = UPLOAD_DIR + nendo + "年" + "/" + class_id + "/" + kamoku + "/" + front + "/" + newFileName;
                    //サーバーに保存
                    while (Files.exists(Path.of(savePath))) {
                        submitCount++;
                        newFileName = String.format("%02d_%d_%s", syusseki, submitCount, fileName);
                        savePath = UPLOAD_DIR + nendo + "年" + "/" + class_id + "/" + kamoku + "/" + front + "/" + newFileName;
                    }
                    
                    File dest = new File(savePath);
                    file.transferTo(dest);

                    System.out.println("保存成功: " + savePath);
                    File fi = new File(savePath);
                
                    FileReader filereader = new FileReader(fi);
                    

                    judge.Judge(savePath,Ans_Dir,back);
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

