package com.study.j2a213.webportal.controller;

import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.service.UserService;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class UserManagementController {
    @Autowired
    private UserService userService;

    @GetMapping("/admin/users")
    public String users(HttpSession session, HttpServletRequest request, Model model) {
        String adminUserId = getAdminUserId(session);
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
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String adminUserId = getAdminUserId(session);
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
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String adminUserId = getAdminUserId(session);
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

    private String getAdminUserId(HttpSession session) {
        Object userId = session.getAttribute("userId");
        if (!(userId instanceof String id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return id;
    }
}
