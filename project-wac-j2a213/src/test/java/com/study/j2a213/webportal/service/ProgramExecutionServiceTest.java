package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class ProgramExecutionServiceTest {

    private final ProgramExecutionService executionService =
            new ProgramExecutionService();

    @Test
    void executesJavaWithArgumentsAndStandardInput() {
        String source = """
            import java.util.Scanner;

            public class Main {
                public static void main(String[] args) {
                    Scanner scanner = new Scanner(System.in);
                    System.out.print(args[0] + ":" + args[1] + ":" + scanner.nextLine());
                }
            }
            """;

        String output = executionService.execute(
                source, "java", List.of("value with spaces", "7"), "input line\n");

        assertEquals("value with spaces:7:input line", output);
    }

    @Test
    void executesJavaStatementSnippet() {
        String output = executionService.execute(
                "System.out.println(\"snippet\");", "java", List.of(), "");

        assertEquals("snippet", output);
    }

    @Test
    void executesJavaStatementSnippetWithImports() {
        String source = """
            import java.util.Scanner;
            System.out.print(new Scanner(System.in).nextLine());
            """;

        String output = executionService.execute(
                source, "java", List.of(), "snippet input\n");

        assertEquals("snippet input", output);
    }

    @Test
    void executesPythonWithArgumentsAndStandardInputWhenPythonIsAvailable()
            throws Exception {
        assumeTrue(pythonAvailable(), "Python interpreter is not installed.");

        String source = """
            import sys
            print(sys.argv[1] + ":" + sys.argv[2] + ":" + input())
            """;

        String output = executionService.execute(
                source, "py", List.of("value with spaces", "7"), "input line\n");

        assertEquals("value with spaces:7:input line", output);
    }

    @Test
    void executesPythonWithMultipleStandardInputLinesWhenPythonIsAvailable()
            throws Exception {
        assumeTrue(pythonAvailable(), "Python interpreter is not installed.");

        String source = """
            print(input("name: "))
            minuend = int(input("minuend: "))
            subtrahend = int(input("subtrahend: "))
            print(minuend - subtrahend)
            """;

        String output = executionService.execute(
                source, "py", List.of(), "こんにちは\n9\n3\n");

        assertEquals("name: こんにちは\nminuend: subtrahend: -6", output);
    }

    private boolean pythonAvailable() throws Exception {
        boolean windows = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
        List<String> command = windows
                ? List.of("py", "-3", "--version")
                : List.of("python3", "--version");
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            return process.waitFor(Duration.ofSeconds(5).toMillis(), TimeUnit.MILLISECONDS)
                    && process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
