package com.study.j2a213.webportal.task;

import java.sql.Date;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class TaskService {
  public boolean update(Integer id) {

    try {
      int result = taskRepository.update(id);

      return result == 1;

    } catch (SQLException e) {
      e.printStackTrace();
    }

    return false;
  }

  public boolean delete(Integer id) {

    try {
      int result = taskRepository.delete(id);

      if (result == 1) {
        return true;
      }

    } catch (SQLException e) {
      e.printStackTrace();
    }

    return false;
  }

  private final TaskRepository taskRepository;

  @Autowired
  public TaskService(TaskRepository taskRepository) {
    this.taskRepository = taskRepository;
  }

  public TaskEntity selectAll(String userId) {

    // DBからデータを取得
    TaskEntity taskEntity = taskRepository.findAll(userId);

    return taskEntity;
  }

  public boolean insert(String userId, String title, String limitday) {
    // Date型へ変換
    Date limitdayDate = null;
    try {
      SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
      limitdayDate = new Date(format.parse(limitday).getTime());
    } catch (ParseException e) {
      e.printStackTrace();// 入力チェック済みのため、変換エラーは起こり得ない

    }

    // TaskData型へ詰め替える(IDはDBで自動採番,完了フラグはデフォルトでfalse)
    TaskData taskData = new TaskData(0, userId, title, limitdayDate, false);

    try {
      taskRepository.save(taskData);
    } catch (SQLException e) {
      e.printStackTrace();
      return false;
    }

    return true;
  }

  boolean validate(String comment, String limitday) {
    // nullチェック、必須チェック、50文字超過チェックィ
    if (comment == null || comment.isBlank() || comment.length() > 50) {
      return false;
    }
    // nullチェック、必須チェックィ
    if (limitday == null || limitday.isBlank()) {
      return false;
    }
    // 日付形式チェック(SimpleDateFomatの変換可否を利用)←
    try {
      SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
      format.parse(limitday);
    } catch (ParseException e) {
      return false;
    }
    return true;
  }
}
