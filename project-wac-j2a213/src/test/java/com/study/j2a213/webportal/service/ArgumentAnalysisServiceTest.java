package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ArgumentAnalysisServiceTest {

    private final ArgumentAnalysisService service = new ArgumentAnalysisService();

    @Test
    void findsJavaArgumentsAndTheirAssignedVariables() {
        String source = """
            public class Sample_ans {
                public static void main(String[] args) {
                    int count = Integer.parseInt(args[0]);
                    String name = args[1];
                    System.out.println(count + name);
                }
            }
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "java");

        assertEquals("required", result.status());
        assertTrue(result.required());
        assertEquals(2, result.count());
        assertEquals("count", result.arguments().get(0).variableName());
        assertEquals("name", result.arguments().get(1).variableName());
    }

    @Test
    void ignoresJavaArgumentMentionsInCommentsAndStrings() {
        String source = """
            public class Sample_ans {
                public static void main(String[] args) {
                    // args[0]
                    String text = "args[1]";
                    System.out.println(text);
                }
            }
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "java");

        assertEquals("not_required", result.status());
        assertFalse(result.required());
        assertEquals(0, result.count());
    }

    @Test
    void doesNotAssumeNoArgumentsWhenOnlyArrayLengthIsChecked() {
        String source = """
            public class Sample_ans {
                public static void main(String[] args) {
                    if (args.length > 0) {
                        System.out.println("optional");
                    }
                }
            }
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "java");

        assertEquals("unknown", result.status());
        assertFalse(result.required());
    }

    @Test
    void findsPythonSysArgvValuesAndAssignedVariables() {
        String source = """
            import sys
            count = int(sys.argv[1])
            name = sys.argv[2]
            print(count, name)
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("required", result.status());
        assertEquals(2, result.count());
        assertEquals("count", result.arguments().get(0).variableName());
        assertEquals("name", result.arguments().get(1).variableName());
    }

    @Test
    void includesEveryPositionUpToTheHighestReferencedArgument() {
        String source = """
            import sys
            third = sys.argv[2]
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("required", result.status());
        assertEquals(2, result.count());
        assertEquals(2, result.arguments().size());
        assertNull(result.arguments().get(0).variableName());
        assertEquals("third", result.arguments().get(1).variableName());
    }

    @Test
    void detectsAnAliasedArgvImport() {
        String source = """
            from sys import argv as command
            number = int(command[1])
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("required", result.status());
        assertEquals(1, result.count());
        assertEquals("number", result.arguments().get(0).variableName());
    }

    @Test
    void doesNotCountPythonArgumentMentionsInCommentsOrStrings() {
        String source = """
            import sys
            # value = sys.argv[1]
            text = "sys.argv[2]"
            print(text)
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("not_required", result.status());
        assertFalse(result.required());
    }

    @Test
    void reportsDynamicPythonArgumentsAsUnknown() {
        String source = """
            import sys
            value = sys.argv[index]
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("unknown", result.status());
        assertFalse(result.required());
    }

    @Test
    void reportsPythonArgumentSlicesAsUnknown() {
        String source = """
            import sys
            values = sys.argv[1:]
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("unknown", result.status());
    }

    @Test
    void reportsArgparseAsUnknownRatherThanNoArguments() {
        String source = """
            import argparse
            parser = argparse.ArgumentParser()
            parser.add_argument("count")
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("unknown", result.status());
        assertFalse(result.required());
    }

    @Test
    void reportsSqlAsNotApplicable() {
        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze("SELECT 1;", "sql");

        assertEquals("not_applicable", result.status());
        assertFalse(result.required());
        assertTrue(result.arguments().isEmpty());
    }

    @Test
    void includesJavaArgumentTypesAndStdinMappings() {
        String source = """
            import java.util.Scanner;
            public class Sample_ans {
                public static void main(String[] args) {
                    int a = Integer.parseInt(args[0]);
                    String name = args[1];
                    Scanner sc = new Scanner(System.in);
                    int c = sc.nextInt();
                    String line = sc.nextLine();
                }
            }
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "java");

        assertEquals("int", result.arguments().get(0).variableType());
        assertEquals("String", result.arguments().get(1).variableType());
        assertEquals("c", result.stdinMappings().get(0).variableName());
        assertEquals("int", result.stdinMappings().get(0).variableType());
        assertEquals("line", result.stdinMappings().get(1).variableName());
    }

    @Test
    void includesPythonArgumentTypesAndStdinMappings() {
        String source = """
            import sys
            count = int(sys.argv[1])
            name = sys.argv[2]
            c = int(input())
            line = input()
            """;

        ArgumentAnalysisService.ArgumentAnalysis result =
                service.analyze(source, "py");

        assertEquals("int", result.arguments().get(0).variableType());
        assertEquals("str", result.arguments().get(1).variableType());
        assertEquals("c", result.stdinMappings().get(0).variableName());
        assertEquals("int", result.stdinMappings().get(0).variableType());
        assertEquals("line", result.stdinMappings().get(1).variableName());
        assertEquals("str", result.stdinMappings().get(1).variableType());
    }
}
