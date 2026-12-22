package com.study.j2a213.webportal.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AnswerFileStorageService {

    private static final Pattern ANSWER_FILE_NAME =
            Pattern.compile("(?i)^.+_ans\\.(java|py|sql)$");
    private static final Pattern CLASS_ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    private final Path storageRoot;

    public AnswerFileStorageService(
            @Value("${app.storage.root:P:/2026_J2/ゼミYY}") String storageRoot) {
        this.storageRoot = Path.of(storageRoot).toAbsolutePath().normalize();
    }

    public Path resolveAnswerFile(
            int nendo,
            String classId,
            String answerFileName) {
        validateNendo(nendo);
        validateClassId(classId);
        validateAnswerFileName(answerFileName);
        return resolveAnswerDirectory(nendo, classId).resolve(answerFileName);
    }

    public Path resolveAnswerDirectory(int nendo, String classId) {
        validateNendo(nendo);
        validateClassId(classId);
        return resolveUnderRoot(nendo + "年", classId, "解答");
    }

    public List<Path> findAnswerFiles(int nendo, String classId) throws IOException {
        Path answerDirectory = resolveAnswerDirectory(nendo, classId);
        if (!Files.isDirectory(answerDirectory, LinkOption.NOFOLLOW_LINKS)) {
            return List.of();
        }

        try (Stream<Path> paths = Files.list(answerDirectory)) {
            return paths
                    .filter(path -> Files.isRegularFile(
                            path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> ANSWER_FILE_NAME.matcher(
                            path.getFileName().toString()).matches())
                    .sorted(Comparator.comparing(
                            (Path path) -> path.getFileName().toString(),
                            String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(Path::toString))
                    .toList();
        }
    }

    public Path resolveStudentSubmissionPath(
            int nendo,
            String classId,
            String subject,
            String taskName,
            String submissionFileName) {
        validateNendo(nendo);
        validateClassId(classId);
        validatePathSegment(subject, "科目名");
        validatePathSegment(taskName, "課題名");
        validatePathSegment(submissionFileName, "提出ファイル名");
        return resolveUnderRoot(
                nendo + "年", classId, subject, taskName, submissionFileName);
    }

    public Path resolveTaskDirectory(
            int nendo,
            String classId,
            String subject,
            String taskName) {
        validateNendo(nendo);
        validateClassId(classId);
        validatePathSegment(subject, "科目名");
        validatePathSegment(taskName, "課題名");
        return resolveUnderRoot(nendo + "年", classId, subject, taskName);
    }

    public String relativeAnswerFilePath(
            int nendo,
            String classId,
            String answerFileName) {
        validateNendo(nendo);
        validateClassId(classId);
        validateAnswerFileName(answerFileName);
        return nendo + "年/" + classId + "/解答/" + answerFileName;
    }

    public Path resolveStoredAnswerFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("解答ファイルパスが正しくありません。");
        }
        Path root = storageRoot.toAbsolutePath().normalize();
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("保存先が許可されたフォルダー外です。");
        }
        return resolved;
    }

    private Path resolveUnderRoot(String... segments) {
        Path resolved = storageRoot;
        for (String segment : segments) {
            validatePathSegment(segment, "フォルダー名");
            resolved = resolved.resolve(segment);
        }
        Path normalized = resolved.normalize();
        if (!normalized.startsWith(storageRoot)) {
            throw new IllegalArgumentException("保存先が許可されたフォルダー外です。");
        }
        return normalized;
    }

    private void validateNendo(int nendo) {
        if (nendo < 2000 || nendo > 9999) {
            throw new IllegalArgumentException("年度が正しくありません。");
        }
    }

    private void validateClassId(String classId) {
        if (classId == null || !CLASS_ID.matcher(classId).matches()) {
            throw new IllegalArgumentException("クラスIDが正しくありません。");
        }
    }

    private void validateAnswerFileName(String fileName) {
        validatePathSegment(fileName, "模範解答ファイル名");
        if (!ANSWER_FILE_NAME.matcher(fileName).matches()) {
            throw new IllegalArgumentException(
                    "模範解答ファイル名は「*_ans.java / py / sql」にしてください。");
        }
    }

    private void validatePathSegment(String segment, String label) {
        if (segment == null
                || segment.isBlank()
                || ".".equals(segment)
                || "..".equals(segment)
                || segment.contains("/")
                || segment.contains("\\")) {
            throw new IllegalArgumentException(label + "が正しくありません。");
        }
    }
}
