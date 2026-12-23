package com.study.j2a213.webportal.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.UserService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class SettingsTeacherController {

    @Autowired
    private UserService userService;

    @Autowired
    private LoginService loginService;

    /**
     * 教師の設定画面のホームページを表示します。
     */
    @GetMapping("/settings/teacher/classes")
    public String classes(
            HttpServletRequest request,
            Model model) {
        String actor_user_id = getValidLoginUserId();
        model.addAttribute("classes", userService.getSettingsClasses(actor_user_id));
        addCsrfToken(request, model);
        return "settings/teacher-classes";
    }

    /**
     * 教師の設定画面で特定のクラスの生徒を表示します。
     */
    @GetMapping("/settings/teacher/students")
    public String students(
            @RequestParam("nendo") int nendo,
            @RequestParam("class_id") String class_id,
            HttpServletRequest request,
            Model model) {
        String actor_user_id = getValidLoginUserId();
        List<UserRepository.AssignedClass> classes = userService.getSettingsClasses(actor_user_id);
        model.addAttribute("classes", classes);
        model.addAttribute(
                "students",
                userService.getClassStudents(actor_user_id, nendo, class_id));
        model.addAttribute("selected_nendo", nendo);
        model.addAttribute("selected_class_id", class_id);
        addCsrfToken(request, model);
        return "settings/teacher-students";
    }

    /**
     * 教師の設定画面で生徒を追加します。
     */
    @PostMapping("/settings/teacher/students/add")
    public String addStudent(
            @RequestParam("user_id") String user_id,
            @RequestParam("password") String password,
            @RequestParam("user_name") String user_name,
            @RequestParam("email") String email,
            @RequestParam("nendo") int nendo,
            @RequestParam("class_id") String class_id,
            @RequestParam("syusseki") int syusseki,
            RedirectAttributes redirect_attributes) {
        String actor_user_id = getValidLoginUserId();
        try {
            userService.addStudentToClass(
                    actor_user_id,
                    new UserData(user_id, password, user_name, email, "STUDENT", true),
                    nendo,
                    class_id,
                    syusseki);
            redirect_attributes.addFlashAttribute("successMessage", "生徒を追加しました。");
        } catch (IllegalArgumentException e) {
            redirect_attributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectToClass(nendo, class_id, redirect_attributes);
    }

    /**
     * 教師の設定画面で生徒を別のクラスに移動します。
     */
    @PostMapping("/settings/teacher/students/move")
    public String moveStudent(
            @RequestParam("student_user_id") String student_user_id,
            @RequestParam("old_nendo") int old_nendo,
            @RequestParam("old_class_id") String old_class_id,
            @RequestParam("new_assignment") String new_assignment,
            @RequestParam("new_syusseki") int new_syusseki,
            RedirectAttributes redirect_attributes) {
        String actor_user_id = getValidLoginUserId();
        try {
            UserRepository.AssignedClass target_assignment = parseAssignment(new_assignment);
            userService.moveStudent(
                    actor_user_id,
                    student_user_id,
                    old_nendo,
                    old_class_id,
                    target_assignment.nendo(),
                    target_assignment.classId(),
                    new_syusseki);
            redirect_attributes.addFlashAttribute("successMessage", "生徒の所属クラスを変更しました。");
        } catch (IllegalArgumentException e) {
            redirect_attributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectToClass(old_nendo, old_class_id, redirect_attributes);
    }

    /**
     * 教師の設定画面で生徒を無効化します。
     */
    @PostMapping("/settings/teacher/students/disable")
    public String disableStudent(
            @RequestParam("student_user_id") String student_user_id,
            @RequestParam("nendo") int nendo,
            @RequestParam("class_id") String class_id,
            RedirectAttributes redirect_attributes) {
        String actor_user_id = getValidLoginUserId();
        try {
            userService.disableStudent(actor_user_id, student_user_id, nendo, class_id);
            redirect_attributes.addFlashAttribute("successMessage", "生徒アカウントを停止しました。");
        } catch (IllegalArgumentException e) {
            redirect_attributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return redirectToClass(nendo, class_id, redirect_attributes);
    }

    /**
     * LoginService経由で有効なログインユーザーIDを取得します。
     * 未ログインまたはアカウント停止済みの場合はセッションが破棄され、401を返します。
     */
    private String getValidLoginUserId() {
        String id = loginService.getLoginUserId();
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ログインが必要です。");
        }
        return id;
    }

    /**
     * 移動先のクラス情報を解析します。
     */
    private UserRepository.AssignedClass parseAssignment(String assignment) {
        String[] parts = assignment.split("\\|", -1);
        if (parts.length != 2 || parts[1].isBlank()) {
            throw new IllegalArgumentException("移動先クラスを選択してください。");
        }
        try {
            return new UserRepository.AssignedClass(Integer.parseInt(parts[0]), parts[1]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("移動先年度が不正です。");
        }
    }

    /**
     * CSRFトークンをモデルに追加します。
     */
    private void addCsrfToken(HttpServletRequest request, Model model) {
        model.addAttribute(
                SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                request.getAttribute(SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE));
    }

    /**
     * クラスページにリダイレクトするためのヘルパーメソッド。
     */
    private String redirectToClass(
            int nendo,
            String class_id,
            RedirectAttributes redirect_attributes) {
        redirect_attributes.addAttribute("nendo", nendo);
        redirect_attributes.addAttribute("class_id", class_id);
        return "redirect:/settings/teacher/students";
    }
}
