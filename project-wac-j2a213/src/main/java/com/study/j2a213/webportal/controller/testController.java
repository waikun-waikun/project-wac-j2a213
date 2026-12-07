package com.study.j2a213.webportal.controller;

// import org.springframework.mail.SimpleMailMessage;
// import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class testController {

    // private final JavaMailSender mailSender;

    // public testController(JavaMailSender mailSender) {
    // this.mailSender = mailSender;
    // }

    // @GetMapping("/test-mail")
    // @ResponseBody
    // public String testMail(@RequestParam("to") String to) {
    // SimpleMailMessage message = new SimpleMailMessage();
    // message.setTo(to);
    // message.setSubject("【Swack】メール送信テスト");
    // message.setText("Spring Boot からの送信テストです。");

    // mailSender.send(message);
    // return "送信処理を実行しました。宛先: " + to;
    // }
}