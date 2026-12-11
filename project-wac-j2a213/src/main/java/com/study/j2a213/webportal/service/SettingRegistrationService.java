package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.repository.UserRepository;

@Service
public class SettingRegistrationService {

    private static final Path TEMP_ROOT =
            Path.of(System.getProperty("java.io.tmpdir"), "webportal-setting");

    private final NamedParameterJdbcTemplate jdbc;
    private final SettingService settingService;
    private final UserRepository userRepository;

    public SettingRegistrationService(
            NamedParameterJdbcTemplate jdbc,
            SettingService settingService,
            UserRepository userRepository) {
        this.jdbc = jdbc;
        this.settingService = settingService;
        this.userRepository = userRepository;
    }

    @Transactional
    public RegistrationResult registerTask(
            String userId,
            int nendo,
            String classId,
            String kamoku,
            int kadaiNo,
            String kadaiName,
            String tempId) throws IOException {

        String normalizedClassId = classId.trim();
        String normalizedKamoku = kamoku.trim();
        String normalizedKadaiName = kadaiName.trim();

        if (!userRepository.isTeacherAssignedToClass(
                userId,
                nendo,
                normalizedClassId)) {
            throw new SecurityException("担当していないクラスには課題を登録できません。");
        }

        String normalizedTempId = normalizeTempId(tempId);
        Path tempRoot = TEMP_ROOT.toAbsolutePath().normalize();
        Path tempDirectory = tempRoot.resolve(normalizedTempId).normalize();

        if (!tempDirectory.startsWith(tempRoot)
                || !Files.isDirectory(tempRoot, LinkOption.NOFOLLOW_LINKS)
                || !Files.isDirectory(tempDirectory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("アップロード情報が見つからないか、有効期限が切れています。");
        }

        List<AnswerFile> answerFiles = readAnswerFiles(tempDirectory);
        if (answerFiles.isEmpty()) {
            throw new IllegalArgumentException("登録できる模範解答ファイルがありません。");
        }

        Map<String, Object> taskParams = new HashMap<>();
        taskParams.put("nendo", nendo);
        taskParams.put("class_id", normalizedClassId);
        taskParams.put("kamoku", normalizedKamoku);
        taskParams.put("kadai_no", kadaiNo);
        taskParams.put("kadai_name", normalizedKadaiName);

        Integer taskId = jdbc.queryForObject("""
            INSERT INTO task_m
                (nendo, class_id, kamoku, kadai_no, kadai_name)
            VALUES
                (:nendo, :class_id, :kamoku, :kadai_no, :kadai_name)
            RETURNING task_id
            """, taskParams, Integer.class);

        if (taskId == null) {
            throw new IllegalStateException("課題IDを取得できませんでした。");
        }

        for (AnswerFile answerFile : answerFiles) {
            Map<String, Object> answerParams = new HashMap<>();
            answerParams.put("task_id", taskId);
            answerParams.put("file_name", answerFile.fileName());
            answerParams.put("file_path", answerFile.relativePath());
            answerParams.put("source_code", answerFile.sourceCode());

            jdbc.update("""
                INSERT INTO task_answer_file
                    (task_id, file_name, file_path, source_code)
                VALUES
                    (:task_id, :file_name, :file_path, :source_code)
                """, answerParams);
        }

        return new RegistrationResult(taskId, answerFiles.size());
    }

    private List<AnswerFile> readAnswerFiles(Path tempDirectory) throws IOException {
        List<Path> paths = settingService.Setting(tempDirectory.toString());
        List<AnswerFile> answerFiles = new ArrayList<>();
        Set<String> fileNames = new HashSet<>();

        for (Path path : paths) {
            Path normalizedPath = path.toAbsolutePath().normalize();

            if (!normalizedPath.startsWith(tempDirectory)
                    || !Files.isRegularFile(normalizedPath, LinkOption.NOFOLLOW_LINKS)
                    || !hasSafeParentDirectories(tempDirectory, normalizedPath)) {
                throw new IllegalArgumentException("不正なアップロードファイルが含まれています。");
            }

            String fileName = normalizedPath.getFileName().toString();
            if (!fileName.matches("(?i)^.+_ans\\.(java|py|sql)$")) {
                throw new IllegalArgumentException("対象外のファイルが含まれています。");
            }
            if (!fileNames.add(fileName)) {
                throw new IllegalArgumentException(
                        "同じファイル名の模範解答が複数あります。ファイル名を変更してください。");
            }

            String relativePath = tempDirectory.relativize(normalizedPath)
                    .toString()
                    .replace("\\", "/");
            String sourceCode = Files.readString(normalizedPath, StandardCharsets.UTF_8);
            answerFiles.add(new AnswerFile(fileName, relativePath, sourceCode));
        }

        return answerFiles;
    }

    private boolean hasSafeParentDirectories(Path root, Path file) {
        Path current = root;
        Path relativeParent = root.relativize(file).getParent();

        if (relativeParent == null) {
            return true;
        }

        for (Path segment : relativeParent) {
            current = current.resolve(segment);
            if (!Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                return false;
            }
        }

        return true;
    }

    private String normalizeTempId(String tempId) {
        if (tempId == null) {
            throw new IllegalArgumentException("一時保存IDが指定されていません。");
        }

        try {
            String normalizedTempId = UUID.fromString(tempId).toString();
            if (!normalizedTempId.equalsIgnoreCase(tempId)) {
                throw new IllegalArgumentException("一時保存IDの形式が正しくありません。");
            }
            return normalizedTempId;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("一時保存IDの形式が正しくありません。", e);
        }
    }

    public record RegistrationResult(int taskId, int answerFileCount) {
    }

    private record AnswerFile(
            String fileName,
            String relativePath,
            String sourceCode) {
    }
}
