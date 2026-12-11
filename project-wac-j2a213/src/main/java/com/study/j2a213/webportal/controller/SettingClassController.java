
package com.study.j2a213.webportal.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.repository.UserRepository.AssignedClass;
import com.study.j2a213.webportal.service.LoginService;

@RestController
@CrossOrigin(origins = {
    "http://127.0.0.1:5501",
    "http://localhost:5501"
}, allowCredentials = "true")
public class SettingClassController {

    private final LoginService loginService;
    private final UserRepository userRepository;

    public SettingClassController(
            LoginService loginService,
            UserRepository userRepository) {

        this.loginService = loginService;
        this.userRepository = userRepository;
    }

    /**
     * ログイン中の教師が担当しているクラス一覧を取得します。
     */
    @GetMapping("/Setting/teacher-classes")
    public ResponseEntity<?> getTeacherClasses() {

        // ログイン確認
        if (!loginService.isLogin()) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("ログインしてください。");
        }

        // ログイン中のユーザーIDを取得
        String userId = loginService.getLoginUserId();

        // 担当クラスを取得
        List<AssignedClass> classes =
                userRepository.findTeacherClasses(userId);

        return ResponseEntity.ok(classes);
    }
}
