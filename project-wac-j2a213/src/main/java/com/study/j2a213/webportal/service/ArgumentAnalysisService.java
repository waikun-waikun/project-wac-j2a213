package com.study.j2a213.webportal.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class ArgumentAnalysisService {

    private static final long MAX_SOURCE_BYTES = 1_000_000;
    private static final int MAX_ARGUMENT_COUNT = 100;
    private static final Pattern JAVA_MAIN_PARAMETER = Pattern.compile(
            "\\bstatic\\s+void\\s+main\\s*\\(\\s*(?:final\\s+)?"
                    + "String\\s*(?:\\[\\s*\\]|\\.\\.\\.)\\s*([\\w$]+)");
    private static final Pattern JAVA_ARGUMENT_REFERENCE =
            Pattern.compile("\\b([\\w$]+)\\s*\\[\\s*(\\d+)\\s*\\]");
    private static final Pattern JAVA_DYNAMIC_ARGUMENT_REFERENCE =
            Pattern.compile("\\b([\\w$]+)\\s*\\[\\s*[^\\]\\d\\s][^\\]]*\\]");
    private static final Pattern PYTHON_SYS_ALIAS =
            Pattern.compile("\\bimport\\s+sys\\s+as\\s+([A-Za-z_]\\w*)");
    private static final Pattern PYTHON_ARGV_ALIAS =
            Pattern.compile("\\bfrom\\s+sys\\s+import\\s+argv(?:\\s+as\\s+([A-Za-z_]\\w*))?");
    private static final Pattern PYTHON_ARGUMENT_PARSER =
            Pattern.compile("\\b(?:argparse\\s*\\.\\s*)?ArgumentParser\\s*\\(");
    private static final Pattern ASSIGNMENT_PREFIX = Pattern.compile(
            "^\\s*(?:final\\s+)?(?:[\\w.$<>\\[\\]]+\\s+)?([\\w$]+)\\s*=\\s*"
                    + "(?:[\\w.$]+\\s*\\(\\s*)*$");
    private static final Pattern PYTHON_ASSIGNMENT_PREFIX = Pattern.compile(
            "^\\s*([A-Za-z_]\\w*)\\s*=\\s*(?:[\\w.]+\\s*\\(\\s*)*$");
    private static final Pattern JAVA_TYPED_ASSIGNMENT = Pattern.compile(
            "^\\s*(?:final\\s+)?([\\w.$<>\\[\\]]+)\\s+([\\w$]+)\\s*=");
    private static final Pattern PYTHON_TYPED_ASSIGNMENT = Pattern.compile(
            "^\\s*([A-Za-z_]\\w*)\\s*=\\s*(?:([A-Za-z_]\\w*)\\s*)?(?:\\(\\s*)?");

    public ArgumentAnalysis analyze(String sourceCode, String extension) {
        if (sourceCode == null) {
            return unknown("ソースが大きすぎるため、引数を解析できませんでした。");
        }

        if ("sql".equalsIgnoreCase(extension)) {
            return new ArgumentAnalysis(
                    "not_applicable",
                    false,
                    0,
                    List.of(),
                    "SQLファイルにはコマンドライン引数はありません。");
        }

        if ("java".equalsIgnoreCase(extension)) {
            return analyzeJava(sourceCode);
        }

        if ("py".equalsIgnoreCase(extension)) {
            return analyzePython(sourceCode);
        }

        return unknown("対応していないファイル形式です。");
    }

    private ArgumentAnalysis analyzeJava(String sourceCode) {
        String code = maskNonCode(sourceCode, true);
        Matcher mainMatcher = JAVA_MAIN_PARAMETER.matcher(code);

        if (!mainMatcher.find()) {
            return unknown("Javaのmainメソッドの引数を特定できませんでした。");
        }

        String parameterName = mainMatcher.group(1);
        Matcher dynamicMatcher = JAVA_DYNAMIC_ARGUMENT_REFERENCE.matcher(code);
        while (dynamicMatcher.find()) {
            if (parameterName.equals(dynamicMatcher.group(1))) {
                return unknown("mainメソッドの引数位置を定数として特定できませんでした。");
            }
        }

        Matcher referenceMatcher = JAVA_ARGUMENT_REFERENCE.matcher(code);
        List<ArgumentUsage> usages = new ArrayList<>();

        while (referenceMatcher.find()) {
            if (!parameterName.equals(referenceMatcher.group(1))) {
                continue;
            }

            int index;
            try {
                index = Integer.parseInt(referenceMatcher.group(2));
            } catch (NumberFormatException e) {
                return unknown("mainメソッドの引数位置を特定できませんでした。");
            }

            if (index >= MAX_ARGUMENT_COUNT) {
                return unknown("引数の数が上限を超えるため、自動入力欄を作成できません。");
            }

            usages.add(new ArgumentUsage(
                    index,
                    findAssignmentDetails(code, referenceMatcher.start(), false)
                            .variableName(),
                    findAssignmentDetails(code, referenceMatcher.start(), false)
                            .variableType()));
        }

        if (usages.isEmpty()) {
            Matcher parameterUseMatcher =
                    Pattern.compile("\\b" + Pattern.quote(parameterName) + "\\b")
                            .matcher(code);
            int parameterUseCount = 0;
            while (parameterUseMatcher.find()) {
                parameterUseCount++;
            }
            if (parameterUseCount > 1) {
                return unknown(
                        "mainメソッドの引数配列は参照されていますが、必要数を特定できませんでした。");
            }
        }

        ArgumentAnalysis analysis = buildAnalysis(
                usages,
                "Javaのmainメソッド内で引数配列を確認しました。");
        return withStdinMappings(analysis, analyzeJavaStdin(code));
    }

    private ArgumentAnalysis analyzePython(String sourceCode) {
        String code = maskNonCode(sourceCode, false);

        if (PYTHON_ARGUMENT_PARSER.matcher(code).find()) {
            return unknown(
                    "argparseを使用しているため、オプション引数を自動判定できません。");
        }

        String argvExpression = findPythonArgvExpression(code);
        Pattern dynamicPattern = Pattern.compile(
                "\\b" + argvExpression
                        + "\\s*\\[\\s*(?:[^\\]\\d\\s][^\\]]*|\\d+\\s*:)[^\\]]*\\]");
        Matcher dynamicMatcher = dynamicPattern.matcher(code);
        if (dynamicMatcher.find()) {
            return unknown("sys.argvの位置を定数として特定できませんでした。");
        }

        Pattern referencePattern = Pattern.compile(
                "\\b" + argvExpression + "\\s*\\[\\s*(\\d+)\\s*\\]");
        Matcher referenceMatcher = referencePattern.matcher(code);
        List<ArgumentUsage> usages = new ArrayList<>();

        while (referenceMatcher.find()) {
            int scriptIndex;
            try {
                scriptIndex = Integer.parseInt(referenceMatcher.group(1));
            } catch (NumberFormatException e) {
                return unknown("sys.argvの位置を特定できませんでした。");
            }

            if (scriptIndex == 0) {
                continue;
            }
            if (scriptIndex > MAX_ARGUMENT_COUNT) {
                return unknown("引数の数が上限を超えるため、自動入力欄を作成できません。");
            }

            usages.add(new ArgumentUsage(
                    scriptIndex - 1,
                    findAssignmentDetails(code, referenceMatcher.start(), true)
                            .variableName(),
                    findAssignmentDetails(code, referenceMatcher.start(), true)
                            .variableType()));
        }

        if (!usages.isEmpty()) {
            ArgumentAnalysis analysis = buildAnalysis(
                    usages,
                    "Pythonのsys.argv参照を確認しました。");
            return withStdinMappings(analysis, analyzePythonStdin(code));
        }

        if (Pattern.compile("\\b" + argvExpression + "\\b").matcher(code).find()) {
            return unknown("sys.argvの使用はありますが、位置を特定できませんでした。");
        }
        if (Pattern.compile("\\bargv\\s*\\[").matcher(code).find()) {
            return unknown("argv配列の別名を特定できず、引数の要否を判定できませんでした。");
        }

        ArgumentAnalysis analysis = new ArgumentAnalysis(
                "not_required",
                false,
                0,
                List.of(),
                "ソースからコマンドライン引数の参照を確認できませんでした。");
        return withStdinMappings(analysis, analyzePythonStdin(code));
    }

    private List<StdinInfo> analyzeJavaStdin(String code) {
        Pattern scannerPattern = Pattern.compile(
                "(?:([\\w.$<>\\[\\]]+)\\s+)?([\\w$]+)\\s*=\\s*[\\w$]+"
                        + "\\s*\\.\\s*next(Int|Long|Double|Float|Line|Byte|Short|Boolean)?"
                        + "\\s*\\(");
        Pattern readLinePattern = Pattern.compile(
                "(?:([\\w.$<>\\[\\]]+)\\s+)?([\\w$]+)\\s*=\\s*[\\w$]+"
                        + "\\s*\\.\\s*readLine\\s*\\(");
        List<StdinInfo> mappings = new ArrayList<>();
        Matcher matcher = scannerPattern.matcher(code);
        int position = 1;
        while (matcher.find()) {
            String variableName = matcher.group(2);
            String type = matcher.group(1);
            String method = matcher.group(3);
            if (type == null) {
                type = switch (method == null ? "" : method) {
                    case "Int" -> "int";
                    case "Long" -> "long";
                    case "Double" -> "double";
                    case "Float" -> "float";
                    case "Byte" -> "byte";
                    case "Short" -> "short";
                    case "Boolean" -> "boolean";
                    default -> "String";
                };
            }
            mappings.add(new StdinInfo(
                    position - 1,
                    position + "行目",
                    variableName,
                    type));
            position++;
        }
        Matcher readLineMatcher = readLinePattern.matcher(code);
        while (readLineMatcher.find()) {
            String type = readLineMatcher.group(1);
            mappings.add(new StdinInfo(
                    position - 1,
                    position + "行目",
                    readLineMatcher.group(2),
                    type == null ? "String" : type));
            position++;
        }
        mappings.sort(Comparator.comparingInt(StdinInfo::index));
        return mappings;
    }

    private List<StdinInfo> analyzePythonStdin(String code) {
        Pattern inputPattern = Pattern.compile(
                "^\\s*([A-Za-z_]\\w*)\\s*=\\s*"
                        + "(?:(int|float|bool|str)\\s*\\(\\s*)?input\\s*\\(",
                Pattern.MULTILINE);
        Pattern readLinePattern = Pattern.compile(
                "^\\s*([A-Za-z_]\\w*)\\s*=\\s*"
                        + "(?:sys\\s*\\.\\s*stdin\\s*\\.\\s*readline|stdin\\s*\\.\\s*readline)",
                Pattern.MULTILINE);
        List<StdinInfo> mappings = new ArrayList<>();
        Matcher matcher = inputPattern.matcher(code);
        int position = 1;
        while (matcher.find()) {
            String type = matcher.group(2);
            mappings.add(new StdinInfo(
                    position - 1,
                    position + "行目",
                    matcher.group(1),
                    type == null ? "str" : type));
            position++;
        }
        Matcher readLineMatcher = readLinePattern.matcher(code);
        while (readLineMatcher.find()) {
            mappings.add(new StdinInfo(
                    position - 1,
                    position + "行目",
                    readLineMatcher.group(1),
                    "str"));
            position++;
        }
        mappings.sort(Comparator.comparingInt(StdinInfo::index));
        return mappings;
    }

    private ArgumentAnalysis withStdinMappings(
            ArgumentAnalysis analysis,
            List<StdinInfo> stdinMappings) {
        return new ArgumentAnalysis(
                analysis.status(),
                analysis.required(),
                analysis.count(),
                analysis.arguments(),
                analysis.message(),
                stdinMappings);
    }

    private String findPythonArgvExpression(String code) {
        Matcher argvAliasMatcher = PYTHON_ARGV_ALIAS.matcher(code);
        if (argvAliasMatcher.find()) {
            String alias = argvAliasMatcher.group(1);
            return Pattern.quote(alias == null ? "argv" : alias);
        }

        Matcher sysAliasMatcher = PYTHON_SYS_ALIAS.matcher(code);
        if (sysAliasMatcher.find()) {
            return Pattern.quote(sysAliasMatcher.group(1)) + "\\s*\\.\\s*argv";
        }

        return "sys\\s*\\.\\s*argv";
    }

    private ArgumentAnalysis buildAnalysis(
            List<ArgumentUsage> usages,
            String message) {
        if (usages.isEmpty()) {
            return new ArgumentAnalysis(
                    "not_required",
                    false,
                    0,
                    List.of(),
                    "ソースからコマンドライン引数の参照を確認できませんでした。");
        }

        usages.sort(Comparator.comparingInt(ArgumentUsage::index));
        int argumentCount = usages.get(usages.size() - 1).index() + 1;
        List<ArgumentInfo> arguments = new ArrayList<>();

        for (int index = 0; index < argumentCount; index++) {
            final int argumentIndex = index;
            Set<String> variableNames = new TreeSet<>(usages.stream()
                    .filter(usage -> usage.index() == argumentIndex)
                    .map(ArgumentUsage::variableName)
                    .filter(name -> name != null && !name.isBlank())
                    .distinct()
                    .toList());
            String variableName = variableNames.isEmpty()
                    ? null
                    : String.join(" / ", variableNames);
            Set<String> variableTypes = new TreeSet<>(usages.stream()
                    .filter(usage -> usage.index() == argumentIndex)
                    .map(ArgumentUsage::variableType)
                    .filter(type -> type != null && !type.isBlank())
                    .distinct()
                    .toList());
            String variableType = variableTypes.isEmpty()
                    ? null
                    : String.join(" / ", variableTypes);

            arguments.add(new ArgumentInfo(index, variableName, variableType));
        }

        return new ArgumentAnalysis(
                "required",
                true,
                argumentCount,
                arguments,
                message);
    }

    private ArgumentUsage findAssignmentDetails(
            String code,
            int referenceStart,
            boolean python) {
        int lineStart = Math.max(
                code.lastIndexOf('\n', referenceStart),
                code.lastIndexOf(';', referenceStart));
        lineStart = Math.max(lineStart, code.lastIndexOf('{', referenceStart));
        lineStart = Math.max(lineStart, code.lastIndexOf('}', referenceStart));
        int lineEnd = code.indexOf('\n', referenceStart);
        if (lineEnd < 0) {
            lineEnd = code.length();
        }
        String line = code.substring(lineStart + 1, lineEnd);
        if (python) {
            Matcher assignmentMatcher =
                    Pattern.compile("^\\s*([A-Za-z_]\\w*)\\s*=\\s*(.*)$")
                            .matcher(line);
            if (assignmentMatcher.find()) {
                String variableName = assignmentMatcher.group(1);
                String rightSide = assignmentMatcher.group(2);
                String variableType = rightSide.matches("(?s).*\\bint\\s*\\(.*")
                        ? "int"
                        : rightSide.matches("(?s).*\\bfloat\\s*\\(.*")
                                ? "float"
                                : rightSide.matches("(?s).*\\bbool\\s*\\(.*")
                                        ? "bool"
                                        : "str";
                return new ArgumentUsage(0, variableName, variableType);
            }
            return new ArgumentUsage(0, null, null);
        }

        Matcher typedMatcher = JAVA_TYPED_ASSIGNMENT.matcher(line);
        if (typedMatcher.find()) {
            return new ArgumentUsage(
                    0,
                    typedMatcher.group(2),
                    typedMatcher.group(1));
        }
        return new ArgumentUsage(0, null, null);
    }

    private ArgumentAnalysis unknown(String message) {
        return new ArgumentAnalysis("unknown", false, 0, List.of(), message);
    }

    public boolean supportsSourceSize(long sizeInBytes) {
        return sizeInBytes >= 0 && sizeInBytes <= MAX_SOURCE_BYTES;
    }

    private String maskNonCode(String source, boolean java) {
        StringBuilder masked = new StringBuilder(source.length());
        int index = 0;
        int state = 0;
        char quote = 0;

        while (index < source.length()) {
            char current = source.charAt(index);
            char next = index + 1 < source.length()
                    ? source.charAt(index + 1)
                    : '\0';

            if (state == 0) {
                if (java && current == '/' && next == '/') {
                    masked.append("  ");
                    index += 2;
                    state = 1;
                } else if (java && current == '/' && next == '*') {
                    masked.append("  ");
                    index += 2;
                    state = 2;
                } else if (!java && current == '#') {
                    masked.append(' ');
                    index++;
                    state = 1;
                } else if (java && source.startsWith("\"\"\"", index)) {
                    masked.append("   ");
                    index += 3;
                    state = 4;
                } else if (!java
                        && (current == '"' || current == '\'')
                        && index + 2 < source.length()
                        && source.charAt(index + 1) == current
                        && source.charAt(index + 2) == current) {
                    quote = current;
                    masked.append("   ");
                    index += 3;
                    state = 4;
                } else if (current == '"' || current == '\'') {
                    quote = current;
                    masked.append(' ');
                    index++;
                    state = 3;
                } else {
                    masked.append(current);
                    index++;
                }
                continue;
            }

            if (current == '\n') {
                masked.append('\n');
                index++;
                if (state == 1 || (state == 3 && !java)) {
                    state = 0;
                }
                continue;
            }

            if (state == 1) {
                masked.append(' ');
                index++;
            } else if (state == 2) {
                if (current == '*' && next == '/') {
                    masked.append("  ");
                    index += 2;
                    state = 0;
                } else {
                    masked.append(' ');
                    index++;
                }
            } else if (state == 3) {
                masked.append(' ');
                index++;
                if (current == '\\' && index < source.length()) {
                    char escaped = source.charAt(index);
                    masked.append(escaped == '\n' ? '\n' : ' ');
                    index++;
                } else if (current == quote) {
                    state = 0;
                }
            } else {
                boolean closesTextBlock = java
                        ? source.startsWith("\"\"\"", index)
                        : index + 2 < source.length()
                                && source.charAt(index) == quote
                                && source.charAt(index + 1) == quote
                                && source.charAt(index + 2) == quote;
                if (closesTextBlock) {
                    masked.append("   ");
                    index += 3;
                    state = 0;
                } else {
                    masked.append(' ');
                    index++;
                }
            }
        }

        return masked.toString();
    }

    public record ArgumentAnalysis(
            String status,
            boolean required,
            int count,
            List<ArgumentInfo> arguments,
            String message,
            List<StdinInfo> stdinMappings) {
        public ArgumentAnalysis(
                String status,
                boolean required,
                int count,
                List<ArgumentInfo> arguments,
                String message) {
            this(status, required, count, arguments, message, List.of());
        }
    }

    public record ArgumentInfo(int index, String variableName, String variableType) {
        public ArgumentInfo(int index, String variableName) {
            this(index, variableName, null);
        }
    }

    public record StdinInfo(
            int index,
            String position,
            String variableName,
            String variableType) {
    }

    private record ArgumentUsage(
            int index,
            String variableName,
            String variableType) {
    }
}
