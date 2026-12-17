package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
    private final UserRepository userRepository;
    private final AnswerFileStorageService answerFileStorageService;

    public SettingRegistrationService(
            NamedParameterJdbcTemplate jdbc,
            UserRepository userRepository,
            AnswerFileStorageService answerFileStorageService) {
        this.jdbc = jdbc;
        this.userRepository = userRepository;
        this.answerFileStorageService = answerFileStorageService;
    }

    public List<StagedAnswerFileData> inspectStagedTasks(
            String userId,
            List<ClassSelection> classes,
            String tempId,
            Map<String, String> fileSubjects) throws IOException {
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

        List<StagedAnswerFile> stagedAnswerFiles =
                readStagedAnswerFiles(tempId, fileSubjects);
        if (stagedAnswerFiles.isEmpty()) {
            throw new IllegalArgumentException(
                    "登録する模範解答ファイルをドロップしてください。");
        }

        List<StagedAnswerFileData> stagedData = new ArrayList<>();
        for (StagedAnswerFile stagedFile : stagedAnswerFiles) {
            for (ClassSelection selectedClass : normalizedClasses) {
                Map<String, Object> duplicateParams = new HashMap<>();
                duplicateParams.put("nendo", selectedClass.nendo());
                duplicateParams.put("class_id", selectedClass.classId());
                duplicateParams.put("file_name", stagedFile.fileName());
                Integer duplicateCount = jdbc.queryForObject("""
                    SELECT COUNT(*)
                    FROM task_answer_file af
                    JOIN task_m tm ON tm.task_id = af.task_id
                    WHERE tm.nendo = :nendo
                      AND tm.class_id = :class_id
                      AND LOWER(af.file_name) = LOWER(:file_name)
                    """, duplicateParams, Integer.class);
                if (duplicateCount != null && duplicateCount > 0) {
                    throw new IllegalArgumentException(
                            "このクラスには同じファイル名の課題が登録済みです: "
                                    + stagedFile.fileName());
                }
            }
            stagedData.add(new StagedAnswerFileData(
                    stagedFile.fileName(),
                    stagedFile.subjectName(),
                    normalizedClasses.get(0).nendo(),
                    normalizedClasses.get(0).classId(),
                    Files.readString(
                            stagedFile.path(),
                            StandardCharsets.UTF_8)));
        }
        return List.copyOf(stagedData);
    }

    @Transactional
    public RegistrationResult registerTasks(
            String userId,
            List<ClassSelection> classes,
            String tempId) throws IOException {
        return registerTasks(userId, classes, tempId, Map.of());
    }

    @Transactional
    public RegistrationResult registerTasks(
            String userId,
            List<ClassSelection> classes,
            String tempId,
            Map<String, String> fileSubjects) throws IOException {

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

        List<StagedAnswerFile> stagedAnswerFiles =
                readStagedAnswerFiles(tempId, fileSubjects);
        if (stagedAnswerFiles.isEmpty()) {
            throw new IllegalArgumentException(
                    "登録する模範解答ファイルをドロップしてください。");
        }

        List<PlannedAnswerFile> plannedFiles = new ArrayList<>();
        for (ClassSelection selectedClass : normalizedClasses) {
            for (StagedAnswerFile stagedFile : stagedAnswerFiles) {
                Path destination = answerFileStorageService.resolveAnswerFile(
                        selectedClass.nendo(),
                        selectedClass.classId(),
                        stagedFile.fileName());
                Map<String, Object> duplicateParams = new HashMap<>();
                duplicateParams.put("nendo", selectedClass.nendo());
                duplicateParams.put("class_id", selectedClass.classId());
                duplicateParams.put("file_name", stagedFile.fileName());
                Integer duplicateCount = jdbc.queryForObject("""
                    SELECT COUNT(*)
                    FROM task_answer_file af
                    JOIN task_m tm ON tm.task_id = af.task_id
                    WHERE tm.nendo = :nendo
                      AND tm.class_id = :class_id
                      AND LOWER(af.file_name) = LOWER(:file_name)
                    """, duplicateParams, Integer.class);
                if (duplicateCount != null && duplicateCount > 0) {
                    throw new IllegalArgumentException(
                            "このクラスには同じファイル名の課題が登録済みです: "
                                    + stagedFile.fileName());
                }
                Path taskDirectory =
                        answerFileStorageService.resolveTaskDirectory(
                                selectedClass.nendo(),
                                selectedClass.classId(),
                                stagedFile.subjectName(),
                                taskName(stagedFile.fileName()));
                plannedFiles.add(new PlannedAnswerFile(
                        stagedFile,
                        destination,
                        taskDirectory));
            }
        }

        Set<String> selectedFileNames = new HashSet<>();
        Map<String, String> subjectNames = new HashMap<>();
        for (StagedAnswerFile stagedFile : stagedAnswerFiles) {
            selectedFileNames.add(stagedFile.fileName());
            subjectNames.put(stagedFile.fileName(), stagedFile.subjectName());
        }

        Map<SequenceKey, Integer> nextNumbers = new HashMap<>();
        List<RegisteredTask> registeredTasks = new ArrayList<>();
        List<Path> createdFiles = new ArrayList<>();

        try {
            for (PlannedAnswerFile plannedFile : plannedFiles) {
                Files.createDirectories(plannedFile.destination().getParent());
                Files.createDirectories(plannedFile.taskDirectory());
                try (OutputStream output = Files.newOutputStream(
                        plannedFile.destination(),
                        StandardOpenOption.CREATE_NEW,
                        StandardOpenOption.WRITE)) {
                    createdFiles.add(plannedFile.destination());
                    Files.copy(plannedFile.stagedFile().path(), output);
                }
            }

            for (ClassSelection selectedClass : normalizedClasses) {
                List<AnswerFile> classAnswerFiles =
                        readAnswerFiles(
                                selectedClass,
                                selectedFileNames,
                                subjectNames);

                if (classAnswerFiles.size() != stagedAnswerFiles.size()) {
                    throw new IllegalStateException(
                            "保存した模範解答ファイルを検索できませんでした。");
                }

                for (AnswerFile answerFile : classAnswerFiles) {
                    String subjectName = answerFile.subjectName();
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

                    Integer answerFileId = jdbc.queryForObject("""
                        INSERT INTO task_answer_file
                            (task_id, file_name, file_path, source_code)
                        VALUES
                            (:task_id, :file_name, :file_path, :source_code)
                        RETURNING answer_file_id
                        """, answerParams, Integer.class);

                    if (answerFileId == null) {
                        throw new IllegalStateException(
                                "模範解答ファイルIDを取得できませんでした。");
                    }

                    registeredTasks.add(new RegisteredTask(
                            answerFileId,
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
        } catch (IOException | RuntimeException e) {
            removeCreatedFiles(createdFiles, e);
            throw e;
        }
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

    private String defaultSubjectName(String fileName) {
        int extensionSeparator = fileName.lastIndexOf('.');
        if (extensionSeparator < 0) {
            throw new IllegalArgumentException("ファイル形式を判定できません。");
        }
        return switch (fileName.substring(extensionSeparator + 1)
                .toLowerCase(Locale.ROOT)) {
            case "java" -> "Java";
            case "py" -> "Python";
            case "sql" -> "SQL";
            default -> throw new IllegalArgumentException(
                    "対応していない模範解答ファイルです: " + fileName);
        };
    }

    private String validateSubjectName(String subjectName) {
        String normalized = subjectName.trim();
        if (normalized.isBlank()
                || normalized.length() > 50
                || normalized.contains("/")
                || normalized.contains("\\")
                || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(
                    "科目名は1～50文字で設定してください。");
        }
        return normalized;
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

    private List<StagedAnswerFile> readStagedAnswerFiles(
            String tempId,
            Map<String, String> fileSubjects)
            throws IOException {
        String normalizedTempId = normalizeTempId(tempId);
        Path tempRoot = TEMP_ROOT.toAbsolutePath().normalize();
        Path tempDirectory = tempRoot.resolve(normalizedTempId).normalize();
        if (!tempDirectory.startsWith(tempRoot)
                || !Files.isDirectory(tempDirectory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException(
                    "アップロード情報が見つからないか、有効期限が切れています。");
        }

        List<StagedAnswerFile> stagedFiles = new ArrayList<>();
        Set<String> fileNames = new HashSet<>();
        Map<String, String> requestedSubjects = fileSubjects == null
                ? Map.of()
                : fileSubjects;
        try (var paths = Files.list(tempDirectory)) {
            for (Path path : paths.toList()) {
                if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalArgumentException(
                            "アップロード情報に不正なファイルが含まれています。");
                }
                String fileName = path.getFileName().toString();
                if (!fileName.matches("(?i)^.+_ans\\.(java|py|sql)$")) {
                    throw new IllegalArgumentException(
                            "対象外のファイルがアップロードされています。");
                }
                if (!fileNames.add(fileName.toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException(
                            "同じ名前の模範解答ファイルが複数あります。");
                }
                taskName(fileName);
                String subjectName = requestedSubjects.get(fileName);
                if (!requestedSubjects.isEmpty() && subjectName == null) {
                    throw new IllegalArgumentException(
                            "模範解答ファイルの科目名が指定されていません: "
                                    + fileName);
                }
                stagedFiles.add(new StagedAnswerFile(
                        fileName,
                        path,
                        subjectName == null
                                ? defaultSubjectName(fileName)
                                : validateSubjectName(subjectName)));
            }
        }
        if (!requestedSubjects.isEmpty()
                && requestedSubjects.size() != stagedFiles.size()) {
            throw new IllegalArgumentException(
                    "科目名の指定と模範解答ファイルの件数が一致しません。");
        }
        stagedFiles.sort((left, right) ->
                left.fileName().compareToIgnoreCase(right.fileName()));
        return stagedFiles;
    }

    private List<AnswerFile> readAnswerFiles(
            ClassSelection selectedClass,
            Set<String> selectedFileNames,
            Map<String, String> subjectNames) throws IOException {
        List<Path> paths = answerFileStorageService.findAnswerFiles(
                selectedClass.nendo(),
                selectedClass.classId());
        List<AnswerFile> answerFiles = new ArrayList<>();

        for (Path path : paths) {
            String fileName = path.getFileName().toString();
            if (!selectedFileNames.contains(fileName)) {
                continue;
            }
            String storedRelativePath =
                    answerFileStorageService.relativeAnswerFilePath(
                            selectedClass.nendo(),
                            selectedClass.classId(),
                            fileName);
            taskName(fileName);
            String sourceCode = Files.readString(path, StandardCharsets.UTF_8);
            answerFiles.add(new AnswerFile(
                    selectedClass.nendo(),
                    selectedClass.classId(),
                    fileName,
                    storedRelativePath,
                    subjectNames.get(fileName),
                    sourceCode));
        }

        return answerFiles;
    }

    private String normalizeTempId(String tempId) {
        if (tempId == null) {
            throw new IllegalArgumentException("一時保存IDが指定されていません。");
        }
        try {
            String normalizedTempId = UUID.fromString(tempId).toString();
            if (!normalizedTempId.equalsIgnoreCase(tempId)) {
                throw new IllegalArgumentException(
                        "一時保存IDの形式が正しくありません。");
            }
            return normalizedTempId;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "一時保存IDの形式が正しくありません。", e);
        }
    }

    private void removeCreatedFiles(List<Path> paths, Exception cause) {
        for (Path path : paths) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException cleanupError) {
                cause.addSuppressed(cleanupError);
            }
        }
    }

    public record ClassSelection(int nendo, String classId) {
    }

    public record RegisteredTask(
            int answerFileId,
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

    public record StagedAnswerFileData(
            String fileName,
            String subjectName,
            int nendo,
            String classId,
            String sourceCode) {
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
            String subjectName,
            String sourceCode) {
    }

    private record StagedAnswerFile(
            String fileName,
            Path path,
            String subjectName) {
    }

    private record PlannedAnswerFile(
            StagedAnswerFile stagedFile,
            Path destination,
            Path taskDirectory) {
    }
}
