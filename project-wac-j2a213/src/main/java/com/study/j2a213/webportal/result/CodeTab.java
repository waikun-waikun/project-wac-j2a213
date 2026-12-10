package com.study.j2a213.webportal.result;

public record CodeTab(
    Long id,
    String targetId,
    int version,
    String codeContent,
    String executionResult,
    String submittedAt
) {}