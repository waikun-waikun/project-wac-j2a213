package com.study.j2a213.webportal.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.study.j2a213.webportal.bean.Ddata;
import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    /**
     * 指定されたユーザーIDが管理者権限を持つかどうかを判定します。
     *
     * @param userId ユーザーID
     * @return 管理者権限を持つ場合はtrue、そうでない場合はfalse
     */
    public boolean isAdmin(String userId) {
        return userId != null && "ADMIN".equals(userRepository.findEnabledRole(userId));
    }

    /**
     * 指定されたユーザーIDが教師または管理者権限を持つかどうかを判定します。
     *
     * @param userId ユーザーID
     * @return 教師または管理者権限を持つ場合はtrue、そうでない場合はfalse
     */
    public String getEnabledRole(String user_id) {
        return userRepository.findEnabledRole(user_id);
    }

    public List<UserRepository.ManagedUser> getManagedUsers(String adminUserId) {
        requireAdmin(adminUserId);
        return userRepository.findManagedUsers();
    }

    @Transactional
    public void addManagedUser(String adminUserId, UserData userData) {
        requireAdmin(adminUserId);

        if (userData.user_id() == null || userData.user_id().isBlank()
                || userData.user_id().length() > 9) {
            throw new IllegalArgumentException("ユーザーIDは1～9文字で入力してください。");
        }
        if (userData.password() == null || userData.password().length() < 4) {
            throw new IllegalArgumentException("初期パスワードは4文字以上で入力してください。");
        }
        if (userData.user_name() == null || userData.user_name().isBlank()
                || userData.user_name().length() > 50) {
            throw new IllegalArgumentException("氏名は1～50文字で入力してください。");
        }
        if (userData.email() == null || userData.email().isBlank()
                || userData.email().length() > 100) {
            throw new IllegalArgumentException("メールアドレスは1～100文字で入力してください。");
        }

        String role = userData.role() == null
                ? ""
                : userData.role().trim().toUpperCase(Locale.ROOT);
        if (!"STUDENT".equals(role) && !"TEACHER".equals(role)) {
            throw new IllegalArgumentException("作成できるユーザー種別は生徒または教師です。");
        }

        UserData newUser = new UserData(
                userData.user_id().trim(),
                userData.password(),
                userData.user_name().trim(),
                userData.email().trim(),
                role,
                true);
        if (!userRepository.user_mAdd(newUser)) {
            throw new IllegalArgumentException("そのユーザーIDはすでに使用されています。");
        }
    }

    @Transactional
    public void setManagedUserEnabled(String adminUserId, String targetUserId, boolean enabled) {
        requireAdmin(adminUserId);
        if (targetUserId == null || targetUserId.isBlank()) {
            throw new IllegalArgumentException("対象ユーザーを指定してください。");
        }
        if (!userRepository.updateManagedUserEnabled(targetUserId, enabled)) {
            throw new IllegalArgumentException("生徒・教師ユーザーが見つかりません。");
        }
    }

    public List<UserRepository.AssignedClass> getSettingsClasses(String actor_user_id) {
        String role = requireTeacherOrAdmin(actor_user_id);
        return "ADMIN".equals(role)
                ? userRepository.findCurrentClasses()
                : userRepository.findTeacherClasses(actor_user_id);
    }

    public List<UserRepository.ClassStudent> getClassStudents(
            String actor_user_id,
            int nendo,
            String class_id) {
        requireClassAccess(actor_user_id, nendo, class_id);
        return userRepository.findCurrentStudents(nendo, class_id);
    }

    @Transactional
    public void addStudentToClass(
            String actor_user_id,
            UserData user_data,
            int nendo,
            String class_id,
            int syusseki) {
        requireClassAccess(actor_user_id, nendo, class_id);
        validateStudentData(user_data);
        validateAttendanceNumber(syusseki);

        UserData new_user = new UserData(
                user_data.user_id().trim(),
                user_data.password(),
                user_data.user_name().trim(),
                user_data.email().trim(),
                "STUDENT",
                true);
        if (!userRepository.user_mAdd(new_user)) {
            throw new IllegalArgumentException("そのユーザーIDはすでに使用されています。");
        }

        if (!userRepository.user_dAdd(new Ddata(
                new_user.user_id(), nendo, class_id, syusseki, true))) {
            throw new IllegalStateException("生徒のクラス所属を登録できませんでした。");
        }
    }

    @Transactional
    public void moveStudent(
            String actor_user_id,
            String student_user_id,
            int old_nendo,
            String old_class_id,
            int new_nendo,
            String new_class_id,
            int new_syusseki) {
        requireClassAccess(actor_user_id, old_nendo, old_class_id);
        requireClassAccess(actor_user_id, new_nendo, new_class_id);
        validateAttendanceNumber(new_syusseki);

        String student_role = userRepository.findEnabledRoleForUpdate(student_user_id);
        if (!"STUDENT".equals(student_role)
                || !userRepository.hasCurrentAssignment(
                        student_user_id, old_nendo, old_class_id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        userRepository.endAllCurrentAssignments(student_user_id);
        userRepository.insertOrReactivateAssignment(
                new Ddata(student_user_id, new_nendo, new_class_id, new_syusseki, true));
    }

    @Transactional
    public void disableStudent(
            String actor_user_id,
            String student_user_id,
            int nendo,
            String class_id) {
        requireClassAccess(actor_user_id, nendo, class_id);

        String student_role = userRepository.findEnabledRoleForUpdate(student_user_id);
        if (!"STUDENT".equals(student_role)
                || !userRepository.hasCurrentAssignment(student_user_id, nendo, class_id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!userRepository.updateManagedUserEnabled(student_user_id, false)) {
            throw new IllegalStateException("生徒アカウントを停止できませんでした。");
        }
    }

    private String requireTeacherOrAdmin(String actor_user_id) {
        String role = userRepository.findEnabledRole(actor_user_id);
        if (!"TEACHER".equals(role) && !"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return role;
    }

    private void requireClassAccess(String actor_user_id, int nendo, String class_id) {
        String role = requireTeacherOrAdmin(actor_user_id);
        boolean allowed = "ADMIN".equals(role)
                ? userRepository.isCurrentClass(nendo, class_id)
                : userRepository.isTeacherAssignedToClass(actor_user_id, nendo, class_id);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void validateStudentData(UserData user_data) {
        if (user_data == null
                || user_data.user_id() == null
                || user_data.user_id().isBlank()
                || user_data.user_id().trim().length() > 9) {
            throw new IllegalArgumentException("ユーザーIDは1～9文字で入力してください。");
        }
        if (user_data.password() == null || user_data.password().length() < 4) {
            throw new IllegalArgumentException("初期パスワードは4文字以上で入力してください。");
        }
        if (user_data.user_name() == null || user_data.user_name().isBlank()
                || user_data.user_name().trim().length() > 50) {
            throw new IllegalArgumentException("氏名は1～50文字で入力してください。");
        }
        if (user_data.email() == null || user_data.email().isBlank()
                || user_data.email().trim().length() > 100) {
            throw new IllegalArgumentException("メールアドレスは1～100文字で入力してください。");
        }
    }

    private void validateAttendanceNumber(int syusseki) {
        if (syusseki < 1 || syusseki > Short.MAX_VALUE) {
            throw new IllegalArgumentException("出席番号は1以上で入力してください。");
        }
    }

    private void requireAdmin(String userId) {
        if (userId == null || !"ADMIN".equals(userRepository.findEnabledRole(userId))) {
            throw new IllegalArgumentException("この操作には管理者権限が必要です。");
        }
    }

    // 生徒のクラス変更：現在の所属を1つにする
    @Transactional
    public void changeStudentClass(Ddata newData) {
        String role = userRepository.findRoleForUpdate(newData.user_id());

        if (!"STUDENT".equals(role)) {
            throw new IllegalArgumentException("生徒ユーザーではありません。");
        }

        // 生徒の現在行をすべてfalseにする
        userRepository.endAllCurrentAssignments(newData.user_id());

        // 新しい行を追加。過去に同じ年度・クラスの行があれば再有効化
        userRepository.insertOrReactivateAssignment(newData);
    }

    // 先生の担当クラス追加：他の担当クラスはそのまま残す
    @Transactional
    public void assignTeacherClass(Ddata newData) {
        String role = userRepository.findRoleForUpdate(newData.user_id());

        if (!"TEACHER".equals(role)) {
            throw new IllegalArgumentException("教師ユーザーではありません。");
        }

        // 同じクラスの古い年度の現在行だけをfalseにする
        userRepository.endCurrentAssignmentForClass(
                newData.user_id(), newData.class_id());

        userRepository.insertOrReactivateAssignment(newData);
    }

    // 先生が担当を外れる
    @Transactional
    public void removeTeacherClass(String user_id, String class_id) {
        String role = userRepository.findRoleForUpdate(user_id);

        if (!"TEACHER".equals(role)) {
            throw new IllegalArgumentException("教師ユーザーではありません。");
        }

        userRepository.endCurrentAssignmentForClass(user_id, class_id);
    }
}
