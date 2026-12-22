package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.repository.UserRepository;

@Service
public class TaskManagementService {

    private static final Logger log =
            LoggerFactory.getLogger(TaskManagementService.class);

    private final NamedParameterJdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final AnswerFileStorageService answerFileStorageService;

    public TaskManagementService(
            NamedParameterJdbcTemplate jdbc,
            UserRepository userRepository,
            AnswerFileStorageService answerFileStorageService) {
        this.jdbc = jdbc;
        this.userRepository = userRepository;
        this.answerFileStorageService = answerFileStorageService;
    }

    public List<Map<String, Object>> listSubjects(String userId) {
        requireTeacherId(userId);
        return jdbc.queryForList("""
            SELECT DISTINCT tm.nendo, tm.class_id, tm.kamoku
            FROM task_m tm
            JOIN user_d ud
              ON ud.nendo = tm.nendo
             AND LOWER(ud.class_id) = LOWER(tm.class_id)
            WHERE ud.user_id = :user_id
              AND ud.is_current = TRUE
              AND tm.is_deleted = FALSE
            ORDER BY tm.nendo DESC, tm.class_id, tm.kamoku
            """, Map.of("user_id", userId));
    }

    public List<Map<String, Object>> listTasks(
            String userId,
            int nendo,
            String classId,
            String subject) {
        requireAuthorizedSubject(userId, nendo, classId);
        return jdbc.queryForList("""
            SELECT tm.task_id, tm.nendo, tm.class_id, tm.kamoku,
                   tm.kadai_no, tm.kadai_name,
                   MIN(af.answer_file_id) AS answer_file_id
            FROM task_m tm
            LEFT JOIN task_answer_file af ON af.task_id = tm.task_id
            WHERE tm.nendo = :nendo
              AND LOWER(tm.class_id) = LOWER(:class_id)
              AND tm.kamoku = :subject
              AND tm.is_deleted = FALSE
            GROUP BY tm.task_id, tm.nendo, tm.class_id, tm.kamoku,
                     tm.kadai_no, tm.kadai_name
            ORDER BY tm.kadai_no, tm.kadai_name
            """, Map.of(
                    "nendo", nendo,
                    "class_id", classId,
                    "subject", subject));
    }

    public List<Map<String, Object>> listTrash(String userId) {
        requireTeacherId(userId);
        return jdbc.query("""
            SELECT tm.task_id, tm.nendo, tm.class_id, tm.kamoku,
                   tm.kadai_no, tm.kadai_name, tm.deleted_at,
                   COALESCE(
                       (SELECT STRING_AGG(af.file_name, ', ' ORDER BY af.file_name)
                        FROM task_answer_file af
                        WHERE af.task_id = tm.task_id),
                       ''
                   ) AS answer_files
            FROM task_m tm
            WHERE tm.is_deleted = TRUE
              AND EXISTS (
                  SELECT 1
                  FROM user_d ud
                  WHERE ud.user_id = :user_id
                    AND ud.nendo = tm.nendo
                    AND ud.is_current = TRUE
                    AND LOWER(ud.class_id) = LOWER(tm.class_id)
              )
            ORDER BY tm.deleted_at DESC, tm.kamoku, tm.kadai_no
            """, Map.of("user_id", userId), (rs, rowNum) -> {
                Timestamp deletedAt = rs.getTimestamp("deleted_at");
                Map<String, Object> item = new HashMap<>();
                item.put("taskId", rs.getInt("task_id"));
                item.put("nendo", rs.getInt("nendo"));
                item.put("classId", rs.getString("class_id"));
                item.put("subject", rs.getString("kamoku"));
                item.put("taskNumber", rs.getInt("kadai_no"));
                item.put("taskName", rs.getString("kadai_name"));
                item.put("deletedAt", deletedAt);
                item.put("permanentDeleteAt",
                        deletedAt == null
                                ? null
                                : deletedAt.toLocalDateTime().plusDays(30));
                item.put("answerFiles", rs.getString("answer_files"));
                return item;
            });
    }

    @Transactional
    public int softDeleteTasks(
            String userId,
            int nendo,
            String classId,
            String subject,
            List<Integer> taskIds) {
        requireAuthorizedSubject(userId, nendo, classId);
        if (taskIds == null || taskIds.isEmpty()) {
            throw new IllegalArgumentException("削除する課題を選択してください。");
        }
        List<Integer> uniqueIds = taskIds.stream().distinct().toList();
        Map<String, Object> params = Map.of(
                "nendo", nendo,
                "class_id", classId,
                "subject", subject,
                "task_ids", uniqueIds);
        int count = jdbc.update("""
            UPDATE task_m
            SET is_deleted = TRUE, deleted_at = CURRENT_TIMESTAMP
            WHERE task_id IN (:task_ids)
              AND nendo = :nendo
              AND LOWER(class_id) = LOWER(:class_id)
              AND kamoku = :subject
              AND is_deleted = FALSE
            """, params);
        if (count != uniqueIds.size()) {
            throw new IllegalStateException(
                    "削除対象の課題が変更されています。画面を再読み込みしてください。");
        }
        log.info("Teacher {} moved {} task(s) to trash",
                userId, count);
        return count;
    }

    @Transactional
    public int softDeleteSubject(
            String userId,
            int nendo,
            String classId,
            String subject) {
        requireAuthorizedSubject(userId, nendo, classId);
        Map<String, Object> params = Map.of(
                "nendo", nendo,
                "class_id", classId,
                "subject", subject);
        int count = jdbc.update("""
            UPDATE task_m
            SET is_deleted = TRUE, deleted_at = CURRENT_TIMESTAMP
            WHERE nendo = :nendo
              AND LOWER(class_id) = LOWER(:class_id)
              AND kamoku = :subject
              AND is_deleted = FALSE
            """, params);
        log.info("Teacher {} moved subject {} ({} task(s)) to trash",
                userId, subject, count);
        return count;
    }

    @Transactional
    public int saveTaskOrder(
            String userId,
            int nendo,
            String classId,
            String subject,
            List<Integer> taskIds) {
        requireAuthorizedSubject(userId, nendo, classId);
        if (taskIds == null || taskIds.isEmpty()) {
            throw new IllegalArgumentException("並べ替える課題を選択してください。");
        }

        List<Integer> uniqueIds = taskIds.stream().distinct().toList();
        if (uniqueIds.size() != taskIds.size()) {
            throw new IllegalArgumentException("課題が重複しています。");
        }

        List<Integer> existingIds = jdbc.queryForList("""
            SELECT task_id
            FROM task_m
            WHERE nendo = :nendo
              AND LOWER(class_id) = LOWER(:class_id)
              AND kamoku = :subject
              AND is_deleted = FALSE
            """, Map.of(
                    "nendo", nendo,
                    "class_id", classId,
                    "subject", subject),
                Integer.class);
        if (existingIds.size() != uniqueIds.size()
                || !existingIds.containsAll(uniqueIds)) {
            throw new IllegalArgumentException(
                    "課題一覧と並べ替え対象が一致しません。");
        }

        Map<String, Object> tempParams = new HashMap<>();
        tempParams.put("nendo", nendo);
        tempParams.put("class_id", classId);
        tempParams.put("subject", subject);
        tempParams.put("task_ids", uniqueIds);
        jdbc.update("""
            UPDATE task_m
            SET kadai_no = 100000 + kadai_no
            WHERE task_id IN (:task_ids)
            """, tempParams);

        for (int index = 0; index < uniqueIds.size(); index++) {
            jdbc.update("""
                UPDATE task_m
                SET kadai_no = :kadai_no
                WHERE task_id = :task_id
                """, Map.of(
                        "kadai_no", index + 1,
                        "task_id", uniqueIds.get(index)));
        }
        log.info("Teacher {} saved task order for subject {}",
                userId, subject);
        return uniqueIds.size();
    }

    @Transactional
    public int restoreTasks(String userId, List<Integer> taskIds) {
        requireTeacherId(userId);
        requireTaskSelection(taskIds);
        List<Integer> authorizedIds = findAuthorizedTrashTaskIds(userId, taskIds);
        if (authorizedIds.size() != taskIds.stream().distinct().count()) {
            throw new SecurityException("復元権限のない課題が含まれています。");
        }
        int count = jdbc.update("""
            UPDATE task_m
            SET is_deleted = FALSE, deleted_at = NULL
            WHERE task_id IN (:task_ids) AND is_deleted = TRUE
            """, Map.of("task_ids", authorizedIds));
        log.info("Teacher {} restored {} task(s)", userId, count);
        return count;
    }

    @Transactional
    public int permanentlyDeleteTasks(
            String userId,
            List<Integer> taskIds) {
        requireTeacherId(userId);
        requireTaskSelection(taskIds);
        List<Integer> uniqueIds =
                taskIds.stream().distinct().toList();
        List<Integer> authorizedIds =
                findAuthorizedTrashTaskIds(userId, uniqueIds);
        if (authorizedIds.size() != uniqueIds.size()) {
            throw new SecurityException("完全削除権限のない課題が含まれています。");
        }

        List<String> answerPaths = jdbc.query("""
            SELECT af.file_path
            FROM task_answer_file af
            WHERE af.task_id IN (:task_ids)
            """, Map.of("task_ids", uniqueIds),
                (rs, rowNum) -> rs.getString("file_path"));

        jdbc.update("DELETE FROM task_k WHERE task_id IN (:task_ids)",
                Map.of("task_ids", uniqueIds));
        jdbc.update("""
            DELETE FROM task_testcase
            WHERE answer_file_id IN (
                SELECT answer_file_id
                FROM task_answer_file
                WHERE task_id IN (:task_ids)
            )
            """, Map.of("task_ids", uniqueIds));
        jdbc.update("""
            DELETE FROM task_testcase_set
            WHERE answer_file_id IN (
                SELECT answer_file_id
                FROM task_answer_file
                WHERE task_id IN (:task_ids)
            )
            """, Map.of("task_ids", uniqueIds));
        jdbc.update("""
            DELETE FROM task_answer_file
            WHERE task_id IN (:task_ids)
            """, Map.of("task_ids", uniqueIds));
        int count = jdbc.update("""
            DELETE FROM task_m
            WHERE task_id IN (:task_ids) AND is_deleted = TRUE
            """, Map.of("task_ids", uniqueIds));

        deleteUnsharedAnswerFiles(uniqueIds, answerPaths);
        log.info("Teacher {} permanently deleted {} task(s)",
                userId, count);
        return count;
    }

    @Transactional
    public int purgeExpiredTasks() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        List<Integer> expiredIds = jdbc.queryForList("""
            SELECT task_id
            FROM task_m
            WHERE is_deleted = TRUE
              AND deleted_at IS NOT NULL
              AND deleted_at <= :cutoff
            """, Map.of("cutoff", Timestamp.valueOf(cutoff)),
                Integer.class);
        if (expiredIds.isEmpty()) {
            return 0;
        }

        int deleted = 0;
        for (Integer taskId : expiredIds) {
            try {
                deleted += purgeExpiredTask(taskId);
            } catch (Exception e) {
                log.error("Failed to purge expired task {}", taskId, e);
            }
        }
        return deleted;
    }

    @Transactional
    protected int purgeExpiredTask(int taskId) {
        List<String> answerPaths = jdbc.query("""
            SELECT af.file_path
            FROM task_answer_file af
            WHERE af.task_id = :task_id
            """, Map.of("task_id", taskId),
                (rs, rowNum) -> rs.getString("file_path"));

        jdbc.update("DELETE FROM task_k WHERE task_id = :task_id",
                Map.of("task_id", taskId));
        jdbc.update("""
            DELETE FROM task_testcase
            WHERE answer_file_id IN (
                SELECT answer_file_id
                FROM task_answer_file
                WHERE task_id = :task_id
            )
            """, Map.of("task_id", taskId));
        jdbc.update("""
            DELETE FROM task_testcase_set
            WHERE answer_file_id IN (
                SELECT answer_file_id
                FROM task_answer_file
                WHERE task_id = :task_id
            )
            """, Map.of("task_id", taskId));
        jdbc.update("DELETE FROM task_answer_file WHERE task_id = :task_id",
                Map.of("task_id", taskId));
        int count = jdbc.update("""
            DELETE FROM task_m
            WHERE task_id = :task_id
              AND is_deleted = TRUE
              AND deleted_at IS NOT NULL
              AND deleted_at <= :cutoff
            """, Map.of(
                    "task_id", taskId,
                    "cutoff", Timestamp.valueOf(LocalDateTime.now().minusDays(30))));

        if (count == 1) {
            deleteUnsharedAnswerFiles(List.of(taskId), answerPaths);
        }
        return count;
    }

    private void deleteUnsharedAnswerFiles(
            List<Integer> deletedTaskIds,
            List<String> answerPaths) {
        for (String filePath : answerPaths) {
            try {
                Integer remaining = jdbc.queryForObject("""
                    SELECT COUNT(*)
                    FROM task_answer_file
                    WHERE file_path = :file_path
                    """, Map.of("file_path", filePath), Integer.class);
                if (remaining != null && remaining > 0) {
                    continue;
                }

                Path path = answerFileStorageService.resolveStoredAnswerFile(filePath);
                if (path != null && Files.isRegularFile(
                        path, LinkOption.NOFOLLOW_LINKS)) {
                    Files.deleteIfExists(path);
                    log.info("Deleted answer file {} after task purge", path);
                }
            } catch (IOException | IllegalArgumentException e) {
                log.error("Failed to delete answer file {} for deleted tasks {}",
                        filePath, deletedTaskIds, e);
            }
        }
    }

    private List<Integer> findAuthorizedTrashTaskIds(
            String userId,
            List<Integer> taskIds) {
        return jdbc.query("""
            SELECT tm.task_id
            FROM task_m tm
            WHERE tm.task_id IN (:task_ids)
              AND tm.is_deleted = TRUE
              AND EXISTS (
                  SELECT 1
                  FROM user_d ud
                  WHERE ud.user_id = :user_id
                    AND ud.nendo = tm.nendo
                    AND ud.is_current = TRUE
                    AND LOWER(ud.class_id) = LOWER(tm.class_id)
              )
            """, Map.of("task_ids", taskIds, "user_id", userId),
                (rs, rowNum) -> rs.getInt("task_id"));
    }

    private void requireAuthorizedSubject(
            String userId,
            int nendo,
            String classId) {
        requireTeacherId(userId);
        if (!userRepository.isTeacherAssignedToClass(
                userId, nendo, classId)) {
            throw new SecurityException("担当していないクラスの課題にはアクセスできません。");
        }
    }

    private void requireTeacherId(String userId) {
        if (userId == null || userId.isBlank()
                || "Unknown User".equals(userId)) {
            throw new SecurityException("教師としてログインしてください。");
        }
    }

    private void requireTaskSelection(List<Integer> taskIds) {
        if (taskIds == null || taskIds.isEmpty()
                || taskIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("課題を選択してください。");
        }
    }
}
