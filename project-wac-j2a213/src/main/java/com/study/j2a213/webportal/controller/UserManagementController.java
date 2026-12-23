package com.study.j2a213.webportal.controller;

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
import com.study.j2a213.webportal.service.LoginService;
import com.study.j2a213.webportal.service.UserService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class UserManagementController {

    @Autowired
    private UserService userService;

    @Autowired
    private LoginService loginService;

    @GetMapping("/admin/users")
    public String users(HttpServletRequest request, Model model) {
        String adminUserId = getValidAdminUserId();
        model.addAttribute("users", userService.getManagedUsers(adminUserId));
        model.addAttribute(
                SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE,
                request.getAttribute(SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE));
        return "admin-users";
    }

    @PostMapping("/admin/users")
    public String addUser(
            @RequestParam("user_id") String userId,
            @RequestParam("password") String password,
            @RequestParam("user_name") String userName,
            @RequestParam("email") String email,
            @RequestParam("role") String role,
            RedirectAttributes redirectAttributes) {
        String adminUserId = getValidAdminUserId();
        try {
            userService.addManagedUser(
                    adminUserId,
                    new UserData(userId, password, userName, email, role, true));
            redirectAttributes.addFlashAttribute("successMessage", "ユーザーを追加しました。");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/status")
    public String updateStatus(
            @RequestParam("user_id") String userId,
            @RequestParam("enabled") boolean enabled,
            RedirectAttributes redirectAttributes) {
        String adminUserId = getValidAdminUserId();
        try {
            userService.setManagedUserEnabled(adminUserId, userId, enabled);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    enabled ? "アカウントを再有効化しました。" : "アカウントを停止しました。");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    /**
     * LoginService経由で有効な管理者ユーザーIDを取得します。
     * 未ログインまたはアカウント停止済みの場合はセッションが破棄され、401を返します。
     */
    private String getValidAdminUserId() {
        UserData userData = loginService.getLoginUserData();
        if (userData == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ログインが必要です。");
        }
        if (!"ADMIN".equalsIgnoreCase(userData.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "管理者権限が必要です。");
        }
        return userData.user_id();
    }
}
