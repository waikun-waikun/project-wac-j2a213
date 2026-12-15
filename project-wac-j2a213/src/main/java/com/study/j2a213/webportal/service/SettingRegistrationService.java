package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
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
    private final AnswerFileStorageService answerFileStorageService;

    public SettingRegistrationService(
            NamedParameterJdbcTemplate jdbc,
            SettingService settingService,
            UserRepository userRepository,
            AnswerFileStorageService answerFileStorageService) {
        this.jdbc = jdbc;
        this.settingService = settingService;
        this.userRepository = userRepository;
        this.answerFileStorageService = answerFileStorageService;
    }

    @Transactional
    public RegistrationResult registerTasks(
            String userId,
            List<ClassSelection> classes,
            String tempId) throws IOException {

        if (classes == null || classes.isEmpty()) {
            throw new IllegalArgumentException("担当クラスを1つ以上選択してください。");
        }

        List<ClassSelection> normalizedClasses = new ArrayList<>();
        Set<ClassSelection> selectedClasses = new HashSet<>();

        for (ClassSelection selectedClass : classes) {
            if (selectedClass == null
                    || selectedClass.classId() == null
                    || selectedClass.classId().isBlank()) {
                throw new IllegalArgumentException("クラス情報が正しくありません。");
            }

            ClassSelection normalizedClass = new ClassSelection(
                    selectedClass.nendo(),
                    selectedClass.classId().trim());

            if (!selectedClasses.add(normalizedClass)) {
                throw new IllegalArgumentException("同じクラスが複数選択されています。");
            }

            if (!userRepository.isTeacherAssignedToClass(
                    userId,
                    normalizedClass.nendo(),
                    normalizedClass.classId())) {
                throw new SecurityException("担当していないクラスには課題を登録できません。");
            }

            normalizedClasses.add(normalizedClass);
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

        Map<SequenceKey, Integer> nextNumbers = new HashMap<>();
        List<RegisteredTask> registeredTasks = new ArrayList<>();

        for (ClassSelection selectedClass : normalizedClasses) {
            List<AnswerFile> classAnswerFiles = answerFiles.stream()
                    .filter(answerFile ->
                            answerFile.nendo() == selectedClass.nendo()
                                    && answerFile.classId().equalsIgnoreCase(
                                            selectedClass.classId()))
                    .toList();
            if (classAnswerFiles.isEmpty()) {
                throw new IllegalArgumentException(
                        selectedClass.nendo() + "年/"
                                + selectedClass.classId()
                                + "/解答 に模範解答ファイルがありません。");
            }

            for (AnswerFile answerFile : classAnswerFiles) {
                String subjectName = subjectName(answerFile.fileName());
                String taskName = taskName(answerFile.fileName());
                SequenceKey sequenceKey = new SequenceKey(
                        selectedClass.nendo(),
                        selectedClass.classId(),
                        subjectName);

                int taskNumber = nextNumbers.computeIfAbsent(
                        sequenceKey,
                        key -> findNextTaskNumber(key));

                Map<String, Object> taskParams = new HashMap<>();
                taskParams.put("nendo", selectedClass.nendo());
                taskParams.put("class_id", selectedClass.classId());
                taskParams.put("kamoku", subjectName);
                taskParams.put("kadai_no", taskNumber);
                taskParams.put("kadai_name", taskName);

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

                Map<String, Object> answerParams = new HashMap<>();
                answerParams.put("task_id", taskId);
                answerParams.put("file_name", answerFile.fileName());
                answerParams.put(
                        "file_path",
                        answerFile.relativePath());
                answerParams.put("source_code", answerFile.sourceCode());

                jdbc.update("""
                    INSERT INTO task_answer_file
                        (task_id, file_name, file_path, source_code)
                    VALUES
                        (:task_id, :file_name, :file_path, :source_code)
                    """, answerParams);

                registeredTasks.add(new RegisteredTask(
                        taskId,
                        selectedClass.nendo(),
                        selectedClass.classId(),
                        subjectName,
                        taskNumber,
                        taskName,
                        answerFile.relativePath()));
                nextNumbers.put(sequenceKey, taskNumber + 1);
            }
        }

        return new RegistrationResult(List.copyOf(registeredTasks));
    }

    private int findNextTaskNumber(SequenceKey key) {
        Map<String, Object> params = new HashMap<>();
        params.put("nendo", key.nendo());
        params.put("class_id", key.classId());
        params.put("kamoku", key.subjectName());

        Integer nextNumber = jdbc.queryForObject("""
            SELECT COALESCE(MAX(kadai_no), 0) + 1
            FROM task_m
            WHERE nendo = :nendo
              AND class_id = :class_id
              AND kamoku = :kamoku
            """, params, Integer.class);

        if (nextNumber == null || nextNumber < 1) {
            throw new IllegalStateException("課題番号を取得できませんでした。");
        }

        return nextNumber;
    }

    private String subjectName(String fileName) {
        int extensionSeparator = fileName.lastIndexOf('.');
        if (extensionSeparator < 0) {
            throw new IllegalArgumentException("ファイル形式を判定できません。");
        }
        return switch (fileName.substring(extensionSeparator + 1)
                .toLowerCase(java.util.Locale.ROOT)) {
            case "java" -> "Java";
            case "py" -> "Python";
            case "sql" -> "SQL";
            default -> throw new IllegalArgumentException(
                    "対応していない模範解答ファイルです: " + fileName);
        };
    }

    private String taskName(String fileName) {
        String taskName = fileName
                .replaceFirst("(?i)_ans\\.(java|py|sql)$", "")
                .trim();

        if (taskName.isBlank() || taskName.length() > 100) {
            throw new IllegalArgumentException(
                    "課題名に使用できるファイル名は1～100文字です。");
        }
        return taskName;
    }

    private List<AnswerFile> readAnswerFiles(Path tempDirectory) throws IOException {
        List<Path> paths = settingService.Setting(tempDirectory.toString());
        List<AnswerFile> answerFiles = new ArrayList<>();
        Set<String> relativePaths = new HashSet<>();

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

            String relativePath = tempDirectory.relativize(normalizedPath)
                    .toString()
                    .replace("\\", "/");
            if (!relativePaths.add(relativePath)) {
                throw new IllegalArgumentException(
                        "同じパスのファイルが複数あります。");
            }
            AnswerFileStorageService.AnswerLocation location =
                    answerFileStorageService.parseUploadedAnswerPath(relativePath);
            String storedRelativePath =
                    answerFileStorageService.relativeAnswerFilePath(
                            location.nendo(),
                            location.classId(),
                            location.fileName());
            taskName(fileName);
            String sourceCode = Files.readString(normalizedPath, StandardCharsets.UTF_8);
            answerFiles.add(new AnswerFile(
                    location.nendo(),
                    location.classId(),
                    fileName,
                    storedRelativePath,
                    sourceCode));
        }

        answerFiles.sort(Comparator.comparing(AnswerFile::relativePath));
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

    public record ClassSelection(int nendo, String classId) {
    }

    public record RegisteredTask(
            int taskId,
            int nendo,
            String classId,
            String kamoku,
            int kadaiNo,
            String kadaiName,
            String relativePath) {
    }

    public record RegistrationResult(List<RegisteredTask> tasks) {
    }

    private record SequenceKey(
            int nendo,
            String classId,
            String subjectName) {
    }

    private record AnswerFile(
            int nendo,
            String classId,
            String fileName,
            String relativePath,
            String sourceCode) {
    }
}
