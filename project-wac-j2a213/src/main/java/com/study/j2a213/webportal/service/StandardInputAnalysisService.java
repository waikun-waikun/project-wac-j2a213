package com.study.j2a213.webportal.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class StandardInputAnalysisService {

    private static final Pattern PYTHON_INPUT =
            Pattern.compile("\\binput\\s*\\(");
    private static final Pattern PYTHON_ASSIGNMENT_PREFIX = Pattern.compile(
            "^\\s*([A-Za-z_]\\w*)\\s*=\\s*(?:[\\w.]+\\s*\\(\\s*)*$");
    private static final Pattern JAVA_SCANNER_DECLARATION = Pattern.compile(
            "\\b(?:Scanner\\s+|var\\s+)([\\w$]+)\\s*=\\s*"
                    + "(?:new\\s+Scanner\\s*\\(\\s*System\\s*\\.\\s*in\\s*\\)|"
                    + "new\\s+Scanner\\s*\\()");
    private static final Pattern JAVA_BUFFERED_READER_DECLARATION = Pattern.compile(
            "\\bBufferedReader\\s+([\\w$]+)\\s*=");
    private static final Pattern JAVA_READ_CALL = Pattern.compile(
            "\\b([\\w$]+)\\s*\\.\\s*(nextLine|nextInt|nextLong|nextDouble|"
                    + "nextFloat|nextBoolean|nextShort|nextByte|next|readLine)\\s*\\(");
    private static final Pattern JAVA_ASSIGNMENT_PREFIX = Pattern.compile(
            "^\\s*(?:final\\s+)?(?:[\\w.$<>\\[\\]]+\\s+)?([\\w$]+)\\s*=\\s*$");

    private final ArgumentAnalysisService argumentAnalysisService;

    public StandardInputAnalysisService(
            ArgumentAnalysisService argumentAnalysisService) {
        this.argumentAnalysisService = argumentAnalysisService;
    }

    public List<StandardInputUsage> analyze(String sourceCode, String extension) {
        if (sourceCode == null || extension == null) {
            return List.of();
        }

        if ("py".equalsIgnoreCase(extension)) {
            return analyzePython(sourceCode);
        }
        if ("java".equalsIgnoreCase(extension)) {
            return analyzeJava(sourceCode);
        }
        return List.of();
    }

    private List<StandardInputUsage> analyzePython(String sourceCode) {
        String code = argumentAnalysisService.maskNonCode(sourceCode, false);
        Matcher matcher = PYTHON_INPUT.matcher(code);
        List<StandardInputUsage> usages = new ArrayList<>();
        int sourceLine = 1;
        int previousPosition = 0;

        while (matcher.find()) {
            sourceLine += countLineBreaks(code, previousPosition, matcher.start());
            previousPosition = matcher.start();
            String variableName = findAssignmentTarget(
                    code, matcher.start(), PYTHON_ASSIGNMENT_PREFIX);
            usages.add(new StandardInputUsage(
                    usages.size() + 1,
                    sourceLine,
                    "input()",
                    variableName));
        }
        return List.copyOf(usages);
    }

    private List<StandardInputUsage> analyzeJava(String sourceCode) {
        String code = argumentAnalysisService.maskNonCode(sourceCode, true);
        Set<String> scannerNames = findDeclaredNames(
                JAVA_SCANNER_DECLARATION, code);
        Set<String> readerNames = findDeclaredNames(
                JAVA_BUFFERED_READER_DECLARATION, code);
        Matcher matcher = JAVA_READ_CALL.matcher(code);
        List<StandardInputUsage> usages = new ArrayList<>();
        int sourceLine = 1;
        int previousPosition = 0;

        while (matcher.find()) {
            String receiver = matcher.group(1);
            String method = matcher.group(2);
            boolean scannerRead = scannerNames.contains(receiver)
                    && !"readLine".equals(method);
            boolean bufferedReaderRead = readerNames.contains(receiver)
                    && "readLine".equals(method);
            if (!scannerRead && !bufferedReaderRead) {
                continue;
            }

            sourceLine += countLineBreaks(code, previousPosition, matcher.start());
            previousPosition = matcher.start();
            String variableName = findAssignmentTarget(
                    code, matcher.start(), JAVA_ASSIGNMENT_PREFIX);
            String operation = scannerRead
                    ? "Scanner." + method + "()"
                    : "BufferedReader.readLine()";
            usages.add(new StandardInputUsage(
                    usages.size() + 1,
                    sourceLine,
                    operation,
                    variableName));
        }
        return List.copyOf(usages);
    }

    private Set<String> findDeclaredNames(Pattern declaration, String code) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = declaration.matcher(code);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private String findAssignmentTarget(
            String code,
            int readStart,
            Pattern assignmentPattern) {
        int lineStart = code.lastIndexOf('\n', readStart);
        Matcher matcher = assignmentPattern.matcher(
                code.substring(lineStart + 1, readStart));
        return matcher.matches() ? matcher.group(1) : null;
    }

    private int countLineBreaks(String code, int start, int end) {
        int lineBreaks = 0;
        for (int index = start; index < end; index++) {
            if (code.charAt(index) == '\n') {
                lineBreaks++;
            }
        }
        return lineBreaks;
    }

    public record StandardInputUsage(
            int index,
            int sourceLine,
            String operation,
            String variableName) {
    }
}
