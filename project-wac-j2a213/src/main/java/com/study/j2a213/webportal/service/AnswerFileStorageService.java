package com.study.j2a213.webportal.service;

import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AnswerFileStorageService {

    private static final Pattern ANSWER_FILE_NAME =
            Pattern.compile("(?i)^.+_ans\\.(java|py|sql)$");
    private static final Pattern YEAR_FOLDER = Pattern.compile("^(\\d{4})年$");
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
        validateClassId(classId);
        validateAnswerFileName(answerFileName);
        return resolveUnderRoot(
                nendo + "年", classId, "解答", answerFileName);
    }

    public Path resolveStudentSubmissionPath(
            int nendo,
            String classId,
            String subject,
            String taskName,
            String submissionFileName) {
        validateClassId(classId);
        validatePathSegment(subject, "科目名");
        validatePathSegment(taskName, "課題名");
        validatePathSegment(submissionFileName, "提出ファイル名");
        return resolveUnderRoot(
                nendo + "年", classId, subject, taskName, submissionFileName);
    }

    public String relativeAnswerFilePath(
            int nendo,
            String classId,
            String answerFileName) {
        validateClassId(classId);
        validateAnswerFileName(answerFileName);
        return nendo + "年/" + classId + "/解答/" + answerFileName;
    }

    public AnswerLocation parseUploadedAnswerPath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("解答ファイルの相対パスがありません。");
        }

        String normalized = relativePath.replace('\\', '/');
        if (normalized.startsWith("/") || normalized.matches("^[A-Za-z]:.*")) {
            throw new IllegalArgumentException("解答ファイルの相対パスが不正です。");
        }

        String[] segments = normalized.split("/", -1);
        if (segments.length != 4
                || segments[0].isBlank()
                || segments[1].isBlank()
                || !"解答".equals(segments[2])) {
            throw new IllegalArgumentException(
                    "年度/クラスID/解答/模範解答ファイル のフォルダー構成にしてください。");
        }

        Matcher yearMatcher = YEAR_FOLDER.matcher(segments[0]);
        if (!yearMatcher.matches()) {
            throw new IllegalArgumentException(
                    "年度フォルダー名は「2026年」の形式にしてください。");
        }

        int nendo;
        try {
            nendo = Integer.parseInt(yearMatcher.group(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("年度フォルダー名が正しくありません。", e);
        }
        validateClassId(segments[1]);
        validateAnswerFileName(segments[3]);
        return new AnswerLocation(nendo, segments[1], segments[3]);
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

    public record AnswerLocation(int nendo, String classId, String fileName) {
    }
}
