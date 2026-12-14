package com.study.j2a213.webportal.result;

import java.util.List;

import com.study.j2a213.webportal.bean.CaseResultDto;

public record CodeTab(
    Long id,
    String targetId,
    int version,
    String codeContent,
    String executionResult,
    String submittedAt,
    List<CaseResultDto> caseResults // ← ここに追加！
) {
    // 既存の6引数コンストラクタを呼び出している箇所があってもエラーにならないようにする補助コンストラクタ
    public CodeTab(Long id, String targetId, int version, String codeContent, String executionResult, String submittedAt) {
        this(id, targetId, version, codeContent, executionResult, submittedAt, List.of());
    }
}


