package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class StandardInputAnalysisServiceTest {

    private final StandardInputAnalysisService service =
            new StandardInputAnalysisService(new ArgumentAnalysisService());

    @Test
    void mapsPythonInputsToSourceLinesAndAssignedVariables() {
        String source = """
            print(input("name: "))
            count = int(input())
            total = int(input())
            # ignored = input()
            message = "input()"
            """;

        List<StandardInputAnalysisService.StandardInputUsage> usages =
                service.analyze(source, "py");

        assertEquals(3, usages.size());
        assertEquals(1, usages.get(0).sourceLine());
        assertEquals("input()", usages.get(0).operation());
        assertEquals(null, usages.get(0).variableName());
        assertEquals("count", usages.get(1).variableName());
        assertEquals("total", usages.get(2).variableName());
    }

    @Test
    void mapsJavaScannerReadsToSourceLinesAndAssignedVariables() {
        String source = """
            import java.util.Scanner;
            class Sample {
                void run() {
                    Scanner sc = new Scanner(System.in);
                    int count = sc.nextInt();
                    String name = sc.nextLine();
                    // sc.nextInt()
                }
            }
            """;

        List<StandardInputAnalysisService.StandardInputUsage> usages =
                service.analyze(source, "java");

        assertEquals(2, usages.size());
        assertEquals(5, usages.get(0).sourceLine());
        assertEquals("Scanner.nextInt()", usages.get(0).operation());
        assertEquals("count", usages.get(0).variableName());
        assertEquals(6, usages.get(1).sourceLine());
        assertEquals("name", usages.get(1).variableName());
    }
}
