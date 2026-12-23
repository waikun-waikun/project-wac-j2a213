package com.study.j2a213.webportal.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.study.j2a213.webportal.bean.Ddata;
import com.study.j2a213.webportal.repository.ResultRepository;
import com.study.j2a213.webportal.repository.UserRepository;

@Transactional
@Service
public class ResultService {

    @Autowired
    private ResultRepository resultRepository;

    @Autowired
    private LoginService loginService;

    @Autowired
    private UserRepository userRepository;

    public List<Map<String, Object>> getTaskKList(int nendo, String class_id, int syusseki, String kamoku, int kadai_no) {
        validateAccessScope(nendo, class_id, syusseki);

        return resultRepository.getJoinedTaskKList(nendo, class_id, syusseki, kamoku, kadai_no);
    }

    public void validateAccessScope(int nendo, String classId, int syusseki) {
        // 未ログインチェック
        if (!loginService.isLogin()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "ログインが必要です。");
        }

        String loginUserId = loginService.getLoginUserId();
        String role = loginService.getLoginUserRole();

        if ("ADMIN".equals(role)) {
            // 管理者は全範囲許可
            return;
        } else if ("STUDENT".equals(role)) {
            // 生徒の場合
            Ddata myData = userRepository.getDdata(loginUserId);
            if (myData == null || myData.nendo() != nendo || !Objects.equals(myData.class_id(), classId)
                    || myData.syusseki() != syusseki) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "アクセス権限がありません。");
            }
        } else if ("TEACHER".equals(role)) {
            // 教師の場合
            boolean isAssigned = userRepository.isTeacherAssignedToClass(loginUserId, nendo, classId);
            if (!isAssigned) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "担当範囲外のデータは閲覧できません。");
            }
        } else {
            // 想定外の権限
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "アクセス権限がありません。");
        }
    }
}
