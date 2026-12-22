package com.study.j2a213.webportal.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.study.j2a213.webportal.repository.SubmitRepository;
import com.study.j2a213.webportal.service.LoginService;

@Controller 

public class SubmitController {

    @Autowired 
    private SubmitRepository submitRepository;

    @Autowired 
    private LoginService loginService;

    @GetMapping("/submission_student")
    public String submission_student(Model model) {
        if (loginService.getLoginUserRole() == null) {
            System.out.println("アクセスが拒否されたよ");
            return "index";

        } else if (loginService.getLoginUserRole().equals("STUDENT")) {
            String user_id = loginService.getLoginUserId();

            List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

            model.addAttribute("nendos", nendoList);

            int nendo = Integer.parseInt(String.valueOf(nendoList.get(0)).substring(7, 11));

            model.addAttribute("current_nendo", nendo);

            List<Map<String, Object>> subjectList = submitRepository.getSubjectList(user_id, nendo);

            model.addAttribute("subs", subjectList);

            List<Map<String, Object>> taskList = submitRepository.getTaskList(user_id, nendo);

            model.addAttribute("tasks", taskList);

            System.out.println(taskList);

            return "submission_mng";

        } else {
            System.out.println("アクセスが拒否されたよ");
            loginService.logout();
            return "index";
        }
    }

    @PostMapping("/submission_student")
    public String submission_student_post(@RequestParam("nendoIdx") int nendoIdx, Model model) {
        String user_id = loginService.getLoginUserId();

        List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

        model.addAttribute("nendos", nendoList);

        int nendo = Integer.parseInt(String.valueOf(nendoList.get(nendoIdx)).substring(7, 11));

        model.addAttribute("current_nendo", nendo);

        List<Map<String, Object>> subjectList = submitRepository.getSubjectList(user_id, nendo);

        model.addAttribute("subs", subjectList);

        List<Map<String, Object>> taskList = submitRepository.getTaskList(user_id, nendo);

        model.addAttribute("tasks", taskList);

        return "submission_mng";
    }

    @PostMapping("/sub_teisyutu")
    public String sub_teisyutu(Model model) {
        String user_id = loginService.getLoginUserId();

        List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);
        if (nendoList != null && !nendoList.isEmpty()) {
            int nendo = Integer.parseInt(String.valueOf(nendoList.get(0).get("nendo")));
            model.addAttribute("yearNo", nendo);

            // クラスIDを取得
            List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);
            String classId = (classList != null && !classList.isEmpty())
                    ? String.valueOf(classList.get(0).get("class_id"))
                    : "";
            model.addAttribute("classNo", classId);


            String syusseki = submitRepository.getSyusseki(user_id, nendo);
            model.addAttribute("studentNo", syusseki);
        } else {
            model.addAttribute("yearNo", "");
            model.addAttribute("classNo", "");
            model.addAttribute("studentNo", "");
        }

        return "teisyutu";
    }

    @GetMapping("/sub_logout")
    public String sub_logout() {
        loginService.logout();

        return "index";
    }

    @PostMapping("/sub_result")
    public String sub_result() {
        return "studentResult";
    }

    @GetMapping("/teacherResult")
    public String teacher_result() {
        return "teacherResult";
    }

    @RequestMapping("/studentResult")
    public String studentResult() {
        return "studentResult";
    }

    //------------------------------------------------------------------------

    @GetMapping("/submission_teacher")
    public String submission_teacher(Model model) {
        if (loginService.getLoginUserRole() == null) {
            System.out.println("アクセスが拒否されたよ");

            return "index";

        //スライド用
        } else if (loginService.getLoginUserId().equals("s20252046")) {
            String user_id = loginService.getLoginUserId();

            List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

            model.addAttribute("nendos", nendoList);

            int nendo = Integer.parseInt(String.valueOf(nendoList.get(0)).substring(7, 11));

            model.addAttribute("current_nendo", nendo);

            List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

            model.addAttribute("classes", classList);

            List<Map<String, Object>> subjectList = submitRepository.getSubjectList2(user_id, nendo);

            model.addAttribute("subs", subjectList);

            List<Map<String, Object>> taskList = submitRepository.getTaskList2(user_id, nendo);

            model.addAttribute("tasks", taskList);

            List<Map<String, Object>> memberList = submitRepository.getMemberList(user_id, nendo);

            model.addAttribute("members", memberList);

            List<Map<String, Object>> resultList = submitRepository.getResultList(user_id, nendo);

            model.addAttribute("results", resultList);

            return "submission_mng_class";

        //スライド終わり
        } else if (
            loginService.getLoginUserRole().equals("TEACHER") ||
            loginService.getLoginUserRole().equals("ADMIN")
        ) {
            String user_id = loginService.getLoginUserId();

            List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

            model.addAttribute("nendos", nendoList);

            int nendo = Integer.parseInt(String.valueOf(nendoList.get(0)).substring(7, 11));

            model.addAttribute("current_nendo", nendo);

            List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

            model.addAttribute("classes", classList);

            List<Map<String, Object>> subjectList = submitRepository.getSubjectList2(user_id, nendo);

            model.addAttribute("subs", subjectList);

            List<Map<String, Object>> taskList = submitRepository.getTaskList2(user_id, nendo);

            model.addAttribute("tasks", taskList);

            List<Map<String, Object>> memberList = submitRepository.getMemberList(user_id, nendo);

            model.addAttribute("members", memberList);

            List<Map<String, Object>> resultList = submitRepository.getResultList(user_id, nendo);

            model.addAttribute("results", resultList);

            return "submission_teacher";
        } else {
            System.out.println("アクセスが拒否されたよ");
            loginService.logout();
            return "index";
        }
    }

    @PostMapping("/submission_teacher")
    public String submission_teacher_post(@RequestParam("nendoIdx") int nendoIdx, Model model) {
        String user_id = loginService.getLoginUserId();

        List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

        model.addAttribute("nendos", nendoList);

        int nendo = Integer.parseInt(String.valueOf(nendoList.get(nendoIdx)).substring(7, 11));

        model.addAttribute("current_nendo", nendo);

        List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

        model.addAttribute("classes", classList);

        List<Map<String, Object>> subjectList = submitRepository.getSubjectList2(user_id, nendo);

        model.addAttribute("subs", subjectList);

        List<Map<String, Object>> taskList = submitRepository.getTaskList2(user_id, nendo);

        model.addAttribute("tasks", taskList);

        List<Map<String, Object>> memberList = submitRepository.getMemberList(user_id, nendo);

        model.addAttribute("members", memberList);

        List<Map<String, Object>> resultList = submitRepository.getResultList(user_id, nendo);

        model.addAttribute("results", resultList);

        return "submission_teacher";
    }

    //スライド用
    @PostMapping("/submission_teacherman")
    public String submission_teacher_postman(@RequestParam("nendoIdx") int nendoIdx, Model model) {
        String user_id = loginService.getLoginUserId();

        List<Map<String, Object>> nendoList = submitRepository.getNendoList(user_id);

        model.addAttribute("nendos", nendoList);

        int nendo = Integer.parseInt(String.valueOf(nendoList.get(nendoIdx)).substring(7, 11));

        model.addAttribute("current_nendo", nendo);

        List<Map<String, Object>> classList = submitRepository.getClassList(user_id, nendo);

        model.addAttribute("classes", classList);

        List<Map<String, Object>> subjectList = submitRepository.getSubjectList2(user_id, nendo);

        model.addAttribute("subs", subjectList);

        List<Map<String, Object>> taskList = submitRepository.getTaskList2(user_id, nendo);

        model.addAttribute("tasks", taskList);

        List<Map<String, Object>> memberList = submitRepository.getMemberList(user_id, nendo);

        model.addAttribute("members", memberList);

        List<Map<String, Object>> resultList = submitRepository.getResultList(user_id, nendo);

        model.addAttribute("results", resultList);

        return "submission_mng_class";
    }
}