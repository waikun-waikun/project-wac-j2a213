package com.study.j2a213.webportal.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ProgramExecutionService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProgramExecutionService.class);
    private static final int MAX_OUTPUT_BYTES = 1_000_000;
    private static final Duration COMPILE_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration RUN_TIMEOUT = Duration.ofSeconds(5);
    private static final Pattern PACKAGE_PATTERN =
            Pattern.compile("\\bpackage\\s+([\\w.]+)\\s*;");
    private static final Pattern CLASS_PATTERN =
            Pattern.compile("(?m)^[\\t ]*(?:public\\s+)?(?:final\\s+|abstract\\s+|sealed\\s+|non-sealed\\s+)*(?:class|record|enum)\\s+([A-Za-z_$][\\w$]*)");
    private static final Pattern PACKAGE_OR_IMPORT_PATTERN =
            Pattern.compile("(?m)^[\\t ]*(package\\s+[\\w.]+\\s*;|import\\s+(?:static\\s+)?[\\w.*]+\\s*;)[\\t ]*(?:\\R|$)");

    public String execute(
            String sourceCode,
            String extension,
            List<String> arguments,
            String standardInput) {
        if (sourceCode == null || extension == null) {
            throw new IllegalArgumentException("実行するソースコードがありません。");
        }

        List<String> safeArguments = normalizeArguments(arguments);
        String input = standardInput == null ? "" : standardInput;
        Path workDirectory;
        try {
            workDirectory = Files.createTempDirectory("webportal-judge-");
        } catch (IOException e) {
            throw new ProgramExecutionException("実行用フォルダーを作成できませんでした。", e);
        }

        try {
            String normalizedExtension = extension.toLowerCase(Locale.ROOT);
            if (normalizedExtension.startsWith(".")) {
                normalizedExtension = normalizedExtension.substring(1);
            }

            return switch (normalizedExtension) {
                case "java" -> executeJava(
                        workDirectory, sourceCode, safeArguments, input);
                case "py" -> executePython(
                        workDirectory, sourceCode, safeArguments, input);
                default -> throw new IllegalArgumentException(
                        "対応していない実行言語です: " + extension);
            };
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ProgramExecutionException("プログラムの実行に失敗しました。", e);
        } finally {
            deleteWorkDirectory(workDirectory);
        }
    }

    private String executeJava(
            Path workDirectory,
            String sourceCode,
            List<String> arguments,
            String standardInput) throws IOException, InterruptedException {
        Matcher classMatcher = CLASS_PATTERN.matcher(maskJavaCommentsAndStrings(sourceCode));
        String javaSource = sourceCode;
        String className;
        if (classMatcher.find()) {
            className = classMatcher.group(1);
        } else {
            StringBuilder declarations = new StringBuilder();
            Matcher declarationMatcher = PACKAGE_OR_IMPORT_PATTERN.matcher(sourceCode);
            while (declarationMatcher.find()) {
                declarations.append(declarationMatcher.group(1)).append('\n');
            }
            String snippet = declarationMatcher.replaceAll("");
            javaSource = declarations
                    + "public class Main {\n"
                    + "    public static void main(String[] args) {\n"
                    + snippet
                    + "\n    }\n"
                    + "}\n";
            className = "Main";
        }

        Matcher packageMatcher = PACKAGE_PATTERN.matcher(javaSource);
        String packageName = packageMatcher.find() ? packageMatcher.group(1) : "";
        Path packageDirectory = packageName.isBlank()
                ? workDirectory
                : workDirectory.resolve(packageName.replace('.', '/'));
        Files.createDirectories(packageDirectory);
        Path sourceFile = packageDirectory.resolve(className + ".java");
        Files.writeString(sourceFile, javaSource, StandardCharsets.UTF_8);

        List<String> compileCommand = new ArrayList<>();
        compileCommand.add(resolveJavaTool("javac"));
        compileCommand.add("-encoding");
        compileCommand.add("UTF-8");
        compileCommand.add("-d");
        compileCommand.add(workDirectory.toString());
        compileCommand.add(sourceFile.toString());
        ProcessResult compilation = runProcess(
                compileCommand, workDirectory, "", COMPILE_TIMEOUT);
        if (compilation.exitCode() != 0) {
            throw new ProgramExecutionException(
                    "Javaのコンパイルに失敗しました: " + compilation.output());
        }

        String qualifiedClassName = packageName.isBlank()
                ? className
                : packageName + "." + className;
        List<String> runCommand = new ArrayList<>();
        runCommand.add(resolveJavaTool("java"));
        runCommand.add("-Dfile.encoding=UTF-8");
        runCommand.add("-Dstdout.encoding=UTF-8");
        runCommand.add("-Dstderr.encoding=UTF-8");
        runCommand.add("-cp");
        runCommand.add(workDirectory.toString());
        runCommand.add(qualifiedClassName);
        runCommand.addAll(arguments);

        ProcessResult execution = runProcess(
                runCommand, workDirectory, standardInput, RUN_TIMEOUT);
        if (execution.exitCode() != 0) {
            throw new ProgramExecutionException(
                    "Javaプログラムが異常終了しました: " + execution.output());
        }
        return execution.output().strip();
    }

    private List<String> normalizeArguments(List<String> arguments) {
        if (arguments == null || arguments.isEmpty()) {
            return List.of();
        }
        List<String> normalized = new ArrayList<>();
        for (String argument : arguments) {
            if (argument == null) {
                throw new IllegalArgumentException("コマンドライン引数が正しくありません。");
            }
            String[] lines = argument.split("\\r\\n|\\r|\\n", -1);
            normalized.addAll(List.of(lines));
        }
        while (!normalized.isEmpty()
                && normalized.get(normalized.size() - 1).isEmpty()) {
            normalized.remove(normalized.size() - 1);
        }
        return List.copyOf(normalized);
    }

    private String executePython(
            Path workDirectory,
            String sourceCode,
            List<String> arguments,
            String standardInput) throws IOException, InterruptedException {
        Path sourceFile = workDirectory.resolve("solution.py");
        Files.writeString(sourceFile, sourceCode, StandardCharsets.UTF_8);

        List<String> command = pythonCommand();
        command.add("-X");
        command.add("utf8");
        command.add(sourceFile.toString());
        command.addAll(arguments);

        ProcessResult execution = runProcess(
                command, workDirectory, standardInput, RUN_TIMEOUT);
        if (execution.exitCode() != 0) {
            throw new ProgramExecutionException(
                    "Pythonプログラムが異常終了しました: " + execution.output());
        }
        return execution.output().strip();
    }

    private List<String> pythonCommand() {
        String configuredExecutable = System.getenv("PYTHON_EXECUTABLE");
        if (configuredExecutable != null && !configuredExecutable.isBlank()) {
            return new ArrayList<>(List.of(configuredExecutable));
        }

        boolean windows = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
        List<String> command = new ArrayList<>();
        command.add(windows ? "py" : "python3");
        if (windows) {
            command.add("-3");
        }
        return command;
    }

    private String maskJavaCommentsAndStrings(String sourceCode) {
        StringBuilder masked = new StringBuilder(sourceCode.length());
        int state = 0;
        char quote = 0;
        for (int index = 0; index < sourceCode.length(); index++) {
            char current = sourceCode.charAt(index);
            char next = index + 1 < sourceCode.length()
                    ? sourceCode.charAt(index + 1)
                    : '\0';

            if (state == 0) {
                if (current == '/' && next == '/') {
                    masked.append("  ");
                    index++;
                    state = 1;
                } else if (current == '/' && next == '*') {
                    masked.append("  ");
                    index++;
                    state = 2;
                } else if (current == '"' || current == '\'') {
                    quote = current;
                    masked.append(' ');
                    state = 3;
                } else {
                    masked.append(current);
                }
            } else if (state == 1) {
                if (current == '\n') {
                    masked.append('\n');
                    state = 0;
                } else {
                    masked.append(' ');
                }
            } else if (state == 2) {
                if (current == '*' && next == '/') {
                    masked.append("  ");
                    index++;
                    state = 0;
                } else {
                    masked.append(current == '\n' ? '\n' : ' ');
                }
            } else {
                if (current == '\\' && index + 1 < sourceCode.length()) {
                    masked.append("  ");
                    index++;
                } else if (current == quote) {
                    masked.append(' ');
                    state = 0;
                } else {
                    masked.append(current == '\n' ? '\n' : ' ');
                }
            }
        }
        return masked.toString();
    }

    private String resolveJavaTool(String toolName) {
        String executable = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win")
                        ? toolName + ".exe"
                        : toolName;
        Path javaHomeTool = Path.of(
                System.getProperty("java.home"), "bin", executable);
        return Files.isExecutable(javaHomeTool) ? javaHomeTool.toString() : toolName;
    }

    private ProcessResult runProcess(
            List<String> command,
            Path workingDirectory,
            String standardInput,
            Duration timeout) throws IOException, InterruptedException {
        Process process;
        try {
            process = new ProcessBuilder(command)
                    .directory(workingDirectory.toFile())
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException e) {
            throw new ProgramExecutionException(
                    "実行環境を起動できませんでした: " + command.get(0), e);
        }

        ExecutorService ioExecutor = Executors.newFixedThreadPool(2);
        Future<String> outputFuture = ioExecutor.submit(
                () -> readLimited(process.getInputStream()));
        Future<?> inputFuture = ioExecutor.submit(() -> {
            try (var output = process.getOutputStream()) {
                output.write(standardInput.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                if (process.isAlive()) {
                    throw new ProgramExecutionException(
                            "標準入力をプログラムに渡せませんでした。", e);
                }
            }
        });

        try {
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                process.waitFor();
                throw new ProgramExecutionException(
                        "実行時間が上限（" + timeout.toSeconds() + "秒）を超えました。");
            }

            inputFuture.get(1, TimeUnit.SECONDS);
            return new ProcessResult(process.exitValue(), outputFuture.get(1, TimeUnit.SECONDS));
        } catch (ExecutionException e) {
            throw new ProgramExecutionException("プログラム入出力に失敗しました。", e.getCause());
        } catch (java.util.concurrent.TimeoutException e) {
            process.destroyForcibly();
            throw new ProgramExecutionException("プログラムの入出力が完了しませんでした。", e);
        } finally {
            ioExecutor.shutdownNow();
        }
    }

    private String readLimited(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int bytesRead;
        boolean exceededLimit = false;
        while ((bytesRead = input.read(buffer)) != -1) {
            int remaining = MAX_OUTPUT_BYTES - output.size();
            if (remaining > 0) {
                output.write(buffer, 0, Math.min(remaining, bytesRead));
            }
            exceededLimit |= bytesRead > remaining;
        }
        if (exceededLimit) {
            throw new ProgramExecutionException("標準出力が上限を超えました。");
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    private void deleteWorkDirectory(Path directory) {
        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            logger.warn("採点用一時ファイルを削除できませんでした: {}", path, e);
                        }
                    });
        } catch (IOException e) {
            logger.warn("採点用一時フォルダーを削除できませんでした: {}", directory, e);
        }
    }

    private record ProcessResult(int exitCode, String output) {
    }

    public static class ProgramExecutionException extends RuntimeException {
        public ProgramExecutionException(String message) {
            super(message);
        }

        public ProgramExecutionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
