package com.study.j2a213.webportal.task;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.study.j2a213.webportal.user.LoginService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class TaskController {
  @PostMapping("/task/complete")
  public String completeTask(
      @RequestParam("id") Integer id,
      Model model) {

    boolean isSuccess = taskService.update(id);

    if (isSuccess) {
      model.addAttribute("message", "完了しました");
    } else {
      model.addAttribute("errorMessage", "完了できませんでした");
    }

    return getTaskList(model);
  }

  @PostMapping("/task/delete")
  public String deleteTask(
      @RequestParam("id") Integer id,
      Model model) {

    boolean isSuccess = taskService.delete(id);

    if (isSuccess) {
      model.addAttribute("message", "削除しました");
    } else {
      model.addAttribute("errorMessage", "削除できませんでした");
    }

    return getTaskList(model);
  }

  /** ログインチェック用サービス */
  private final LoginService loginService;

  /** タスク管理の業務ロジッククラス */
  private final TaskService taskService;

  public TaskController(LoginService loginService, TaskService taskService) {
    this.loginService = loginService;
    this.taskService = taskService;
  }

  @GetMapping("/task")
  public String getTaskList(Model model) {

    if (!loginService.isLogin()) {
      return "login";
    }

    TaskEntity taskEntity = taskService.selectAll(loginService.getLoginUserId());

    model.addAttribute("taskEntity", taskEntity);

    return "task/list";
  }

  @PostMapping("/task/insert")
  public String insertTask(
      @RequestParam(name = "title", required = false) String title,
      @RequestParam(name = "limit", required = false) String limit,
      Model model) {
    boolean isValid = taskService.validate(title, limit);
    if (!isValid) {
      model.addAttribute("errorMessage", "入力項目に不備があります");
      return getTaskList(model);
    }

    // 実行結果を取得
    boolean isSuccess = taskService.insert(loginService.getLoginUserId(), title, limit);
    if (isSuccess) {
      model.addAttribute("message", "正常に登録されました");
    } else {
      model.addAttribute("errorMessage", "登録できませんでした。再度登録しなおしてください。");
    }
    // 一覧画面表示のメソッドを呼び出す
    return getTaskList(model);
  }

}
