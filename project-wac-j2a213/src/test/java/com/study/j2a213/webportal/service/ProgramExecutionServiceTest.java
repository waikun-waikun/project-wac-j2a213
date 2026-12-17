package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    void executesJavaWithThreeArguments() {
        String source = """
            public class Main {
                public static void main(String[] args) {
                    System.out.print(args[0] + args[1] + args[2]);
                }
            }
            """;

        String output = executionService.execute(
                source, "java", List.of("こんにちは", "9", "3"), "");

        assertEquals("こんにちは93", output);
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
    void executesJavaPublicClassInPackage() {
        String source = """
            package sample;

            public class Greeting {
                public static void main(String[] args) {
                    System.out.print("hello");
                }
            }
            """;

        String output = executionService.execute(
                source, "java", List.of(), "");

        assertEquals("hello", output);
    }

    @Test
    void ignoresClassTextInsideComment() {
        String source = """
            // public class WrongName {}
            public class Greeting {
                public static void main(String[] args) {
                    System.out.print("ok");
                }
            }
            """;

        String output = executionService.execute(
                source, "java", List.of(), "");

        assertEquals("ok", output);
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
    void executesPythonWithThreeLinesOfStandardInputWhenPythonIsAvailable()
            throws Exception {
        assumeTrue(pythonAvailable(), "Python interpreter is not installed.");

        String source = """
            print(input("表示する文字を入力"))
            i = int(input("引かれる数を入力＞"))
            j = int(input("引く数を入力"))
            print(i - j)
            """;

        String output = executionService.execute(
                source, "py", List.of(), "りんご\n9\n3\n");

        String normalized = output.replace("\r\n", "\n").replace("\r", "\n").strip();
        assertTrue(normalized.contains("りんご"));
        assertTrue(normalized.endsWith("6"));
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
