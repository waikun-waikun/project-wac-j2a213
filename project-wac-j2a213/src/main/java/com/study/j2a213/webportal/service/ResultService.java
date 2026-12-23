package com.study.j2a213.webportal.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.j2a213.webportal.bean.CaseResultDto;
import com.study.j2a213.webportal.bean.Ddata;
import com.study.j2a213.webportal.bean.TestCaseDto;
import com.study.j2a213.webportal.repository.CodeTabRepository;
import com.study.j2a213.webportal.repository.ResultRepository;
import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.result.CodeTab;
import com.study.j2a213.webportal.result.Result;

@Transactional
@Service
public class ResultService {

    @Autowired
    private ResultRepository resultRepository;

    @Autowired
    private CodeTabRepository codeTabRepository;

    @Autowired
    private LoginService loginService;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 内部で検索条件をまとめて扱うためのレコード
    private record SearchCondition(int nendo, String classId, int syusseki, String kamoku, int kadaiNo) {}

    /**
     * /api/search-orders 用のデータ取得処理
     */
    public List<Map<String, Object>> getOrderResults(Result request) {
        // 1. ログイン確認・リクエスト解析・権限チェックを一括実行
        SearchCondition cond = validateAndParseRequest(request);
        if (cond == null) {
            return new ArrayList<>();
        }

        // 2. DBから結果を取得
        List<Map<String, Object>> list = resultRepository.getResultList(
            cond.nendo(),
            cond.classId(),
            cond.syusseki(),
            cond.kamoku(),
            cond.kadaiNo()
        );

        // 3. テストケースの紐付けと未提出時の模範解答マスキング
        if (!list.isEmpty()) {
            Map<String, Object> resultMap = list.get(0);

            // 提出履歴の有無と提出テキストの有無を確認
            List<CodeTab> historyList = codeTabRepository.findHistoryFromTaskK(
                cond.nendo(),
                cond.classId(),
                cond.syusseki(),
                cond.kamoku(),
                cond.kadaiNo()
            );
            Object submittedText = resultMap.get("text");
            boolean isUnsubmitted = historyList.isEmpty()
                    && (submittedText == null || submittedText.toString().isBlank());

            // 生徒本人が未提出の場合は、通信レスポンスから模範解答を完全に除去する
            String role = loginService.getLoginUserRole();
            if ("STUDENT".equals(role) && isUnsubmitted) {
                resultMap.put("model_code", null);
                resultMap.put("model_kekka", null);
                resultMap.put("testCases", new ArrayList<>());
            } else {
                Object taskIdObj = resultMap.get("task_id");
                if (taskIdObj != null) {
                    int taskId = Integer.parseInt(taskIdObj.toString());
                    List<TestCaseDto> testCases = resultRepository.getTestCaseList(taskId);
                    resultMap.put("testCases", testCases);
                }
            }
        }

        return list;
    }

    /**
     * /api/history 用の履歴取得処理
     */
    public List<CodeTab> getCodeHistory(Result request) {
        // 1. ログイン確認・リクエスト解析・権限チェックを一括実行
        SearchCondition cond = validateAndParseRequest(request);
        if (cond == null) {
            return new ArrayList<>();
        }

        // 2. DBから履歴を取得
        List<CodeTab> historyList = codeTabRepository.findHistoryFromTaskK(
            cond.nendo(),
            cond.classId(),
            cond.syusseki(),
            cond.kamoku(),
            cond.kadaiNo()
        );

        // 3. 実行結果のJSONパースとDTO変換
        return historyList.stream().map(tab -> {
            List<CaseResultDto> caseResults = parseExecutionResults(tab.executionResult());
            return new CodeTab(
                tab.id(),
                tab.targetId(),
                tab.version(),
                tab.codeContent(),
                tab.executionResult(),
                tab.submittedAt(),
                caseResults
            );
        }).toList();
    }

    /**
     * 既存の getTaskKList を他から呼んでいる場合のための互換メソッド
     */
    public List<Map<String, Object>> getTaskKList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {
        checkLogin();
        validateAccessScope(nendo, class_id, syusseki);
        return resultRepository.getJoinedTaskKList(nendo, class_id, syusseki, kamoku, kadai_no);
    }

    /**
     * 共通処理：未ログインチェック → パラメータ解析 → 権限・担当範囲チェック
     */
    private SearchCondition validateAndParseRequest(Result request) {
        // ① まず最初に未ログインを 401 で弾く
        checkLogin();

        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "リクエストが不正です。");
        }

        // ② 出席番号の数値変換（不正な文字列なら 400 エラー）
        int syusseki;
        try {
            if (request.getStudentNo() == null) {
                throw new NumberFormatException("studentNo is null");
            }
            syusseki = Integer.parseInt(request.getStudentNo());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "出席番号の形式が不正です。");
        }

        int nendo = request.getYearNo();
        String classId = request.getClassNo();

        // ③ 本人確認・担当範囲確認（権限外なら 403 エラー）
        validateAccessScope(nendo, classId, syusseki);

        // ④ taskNo の分解処理
        String rawTaskNo = request.getTaskNo();
        if (rawTaskNo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "課題番号が指定されていません。");
        }

        String[] taskParts = rawTaskNo.split("_(task|Practice)");
        if (taskParts.length < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "課題番号の形式が不正です。");
        }

        String kamoku = taskParts[0];
        int kadaiNo;
        try {
            kadaiNo = Integer.parseInt(taskParts[1]);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "課題番号の数値変換に失敗しました。");
        }

        return new SearchCondition(nendo, classId, syusseki, kamoku, kadaiNo);
    }

    /**
     * 未ログインチェック（401 Unauthorized）
     */
    private void checkLogin() {
        if (!loginService.isLogin() || loginService.getLoginUserId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ログインが必要です。");
        }
    }

    /**
     * ロールごとの閲覧権限・担当範囲チェック（403 Forbidden）
     */
    public void validateAccessScope(int nendo, String classId, int syusseki) {
        String loginUserId = loginService.getLoginUserId();
        String role = loginService.getLoginUserRole();

        if ("ADMIN".equals(role)) {
            // 管理者は全範囲許可
            return;
        } else if ("STUDENT".equals(role)) {
            // 生徒の場合：自分の年度・クラス・出席番号と完全一致するか確認
            Ddata myData = userRepository.getDdata(loginUserId);
            if (myData == null || myData.nendo() != nendo || !Objects.equals(myData.class_id(), classId)
                    || myData.syusseki() != syusseki) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "アクセス権限がありません。");
            }
        } else if ("TEACHER".equals(role)) {
            // 教師の場合：担当している年度・クラスか確認
            boolean isAssigned = userRepository.isTeacherAssignedToClass(loginUserId, nendo, classId);
            if (!isAssigned) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "担当範囲外のデータは閲覧できません。");
            }
        } else {
            // 想定外の権限
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "アクセス権限がありません。");
        }
    }

    /**
     * 実行結果のJSONパース処理
     */
    private List<CaseResultDto> parseExecutionResults(String executionResult) {
        List<CaseResultDto> list = new ArrayList<>();
        if (executionResult == null || executionResult.isBlank()) {
            return list;
        }

        try {
            if (executionResult.trim().startsWith("[")) {
                List<String> outputs = objectMapper.readValue(
                    executionResult,
                    new TypeReference<List<String>>() {}
                );
                for (int i = 0; i < outputs.size(); i++) {
                    CaseResultDto dto = new CaseResultDto();
                    dto.setSort_order(i + 1);
                    dto.setOutput(outputs.get(i));
                    list.add(dto);
                }
                return list;
            }
        } catch (Exception e) {
            System.err.println("JSONパース失敗（通常文字列として処理します）: " + e.getMessage());
        }

        CaseResultDto dto = new CaseResultDto();
        dto.setSort_order(1);
        dto.setOutput(executionResult);
        list.add(dto);
        return list;
    }
}
