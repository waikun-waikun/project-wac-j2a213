
package com.study.j2a213.webportal.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;

import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.bean.Ddata;

@Repository
public class UserRepository {

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private TokenGenerator tokenGenerator;

    /**
     * 教師が担当しているクラス情報
     */
    public record AssignedClass(
            int nendo,
            String classId) {
    }

    /**
     * 管理画面用にパスワードを除いたユーザー情報
     */
    public record ManagedUser(
            String user_id,
            String user_name,
            String email,
            String role,
            boolean enabled) {
    }

    /**
     * クラスに所属している生徒情報
     */
    public record ClassStudent(
            String user_id,
            String user_name,
            String email,
            int syusseki,
            boolean enabled) {
    }

    /**
     * 入力されたユーザーIDとパスワードにマッチするユーザーデータを取得します。
     */
    public UserData login(String user_id, String password) {

        final String SQL_LOGIN = """
                SELECT user_name, password, email, role, enabled
                FROM user_m
                WHERE user_id = :user_id
                    AND enabled = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);

        List<Map<String, Object>> resultList = jdbc.queryForList(SQL_LOGIN, params);

        if (resultList.size() != 1) {
            return null;
        }

        Map<String, Object> item = resultList.get(0);
        String PasswordHash = (String) item.get("password");

        if (PasswordHash == null
                || !passwordEncoder.matches(password, PasswordHash)) {
            return null;
        }

        String userName = (String) item.get("user_name");
        String email = (String) item.get("email");
        String role = (String) item.get("role");
        boolean enabled = (boolean) item.get("enabled");

        return new UserData(
                user_id,
                "****",
                userName,
                email,
                role,
                enabled);
    }

    /**
     * ログイン中の教師が現在担当しているクラスを取得します。
     */
    public List<AssignedClass> findTeacherClasses(String userId) {

        final String SQL = """
                SELECT DISTINCT
                    ud.nendo,
                    ud.class_id
                FROM user_d ud
                INNER JOIN user_m um
                    ON ud.user_id = um.user_id
                WHERE ud.user_id = :user_id
                    AND um.role = 'TEACHER'
                    AND um.enabled = TRUE
                    AND ud.is_current = TRUE
                ORDER BY ud.nendo DESC, ud.class_id
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId);

        List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);

        return rows.stream()
                .map(row -> new AssignedClass(
                        ((Number) row.get("nendo")).intValue(),
                        (String) row.get("class_id")))
                .toList();
    }

    /**
     * 指定年度・クラスをログイン中の教師が担当しているか確認します。
     */
    public boolean isTeacherAssignedToClass(
            String userId,
            int nendo,
            String classId) {

        final String SQL = """
                SELECT EXISTS (
                    SELECT 1
                    FROM user_d ud
                    INNER JOIN user_m um
                        ON ud.user_id = um.user_id
                    WHERE ud.user_id = :user_id
                        AND ud.nendo = :nendo
                        AND ud.class_id = :class_id
                        AND um.role = 'TEACHER'
                        AND um.enabled = TRUE
                        AND ud.is_current = TRUE
                )
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId);
        params.put("nendo", nendo);
        params.put("class_id", classId);

        return Boolean.TRUE.equals(jdbc.queryForObject(SQL, params, Boolean.class));
    }

    /**
     * ログイン用トークンを保存します。
     */
    public boolean setToken(String user_id, String rawToken) {

        final String SQL_SET_LOGIN_NOW = """
                INSERT INTO token (user_id, login_at, token)
                VALUES (:user_id, NOW(), :token)
                ON CONFLICT (user_id)
                DO UPDATE SET
                    login_at = EXCLUDED.login_at,
                    token = EXCLUDED.token
                """;

        String tokenHash = tokenGenerator.sha256Hex(rawToken);

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("token", tokenHash);

        int updatedRows = jdbc.update(SQL_SET_LOGIN_NOW, params);

        return updatedRows == 1;
    }

    /**
     * ログイン用トークンを検証します。
     */
    public record PasswordResetTokenRecord(
            String userId,
            String tokenHash,
            LocalDateTime expiresAt,
            boolean used,
            String purpose) {
    }

    /**
     * メールアドレスから有効なユーザーを検索します。
     */
    public Optional<UserData> findEnabledUserByEmail(String email) {

        final String SQL = """
                SELECT user_id, password, user_name, email, role, enabled
                FROM user_m
                WHERE email = :email
                    AND enabled = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("email", email);

        List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);

        if (rows.size() != 1) {
            return Optional.empty();
        }

        Map<String, Object> row = rows.get(0);

        return Optional.of(new UserData(
                (String) row.get("user_id"),
                "****",
                (String) row.get("user_name"),
                (String) row.get("email"),
                (String) row.get("role"),
                (boolean) row.get("enabled")));
    }

    /**
     * パスワードリセット用のトークンを保存します。
     */
    public boolean savePasswordResetToken(
            String userId,
            String rawToken,
            LocalDateTime expiresAt,
            String purpose) {

        final String SQL = """
                INSERT INTO password_reset_token
                    (user_id, token_hash, expires_at, purpose, used, created_at)
                VALUES
                    (:user_id, :token_hash, :expires_at, :purpose, false, NOW())
                ON CONFLICT (user_id) DO UPDATE
                SET token_hash = EXCLUDED.token_hash,
                    expires_at = EXCLUDED.expires_at,
                    purpose = EXCLUDED.purpose,
                    used = false,
                    created_at = NOW()
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId);
        params.put("token_hash", tokenGenerator.sha256Hex(rawToken));
        params.put("expires_at", Timestamp.valueOf(expiresAt));
        params.put("purpose", purpose);

        return jdbc.update(SQL, params) == 1;
    }

    /**
     * トークンが有効か確認します。
     */
    public Optional<PasswordResetTokenRecord> findValidTokenByRawToken(
            String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String tokenHash = tokenGenerator.sha256Hex(rawToken);

        final String SQL = """
                SELECT user_id, token_hash, expires_at, used, purpose
                FROM password_reset_token
                WHERE token_hash = :token_hash
                    AND used = false
                    AND expires_at > NOW()
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("token_hash", tokenHash);

        List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);

        if (rows.size() != 1) {
            return Optional.empty();
        }

        Map<String, Object> row = rows.get(0);
        Timestamp expiresAtTs = (Timestamp) row.get("expires_at");

        return Optional.of(new PasswordResetTokenRecord(
                (String) row.get("user_id"),
                (String) row.get("token_hash"),
                expiresAtTs.toLocalDateTime(),
                (boolean) row.get("used"),
                (String) row.get("purpose")));
    }

    /**
     * パスワードを更新し、トークンを使用済みにします。
     */
    public boolean updatePasswordAndConsumeToken(
            String userId,
            String rawToken,
            String newRawPassword,
            String purpose,
            String currentPassword) {

        String tokenHash = tokenGenerator.sha256Hex(rawToken);
        Map<String, Object> userParams = new HashMap<>();
        userParams.put("user_id", userId);

        if ("management".equals(purpose)) {
            if (currentPassword == null || currentPassword.isBlank()) {
                return false;
            }
            final String SELECT_PASSWORD = """
                    SELECT password
                    FROM user_m
                    WHERE user_id = :user_id
                        AND enabled = true
                    FOR UPDATE
                    """;
            List<String> password_hashes = jdbc.query(
                    SELECT_PASSWORD, userParams, (rs, rowNum) -> rs.getString("password"));
            if (password_hashes.size() != 1
                    || !passwordEncoder.matches(currentPassword, password_hashes.get(0))) {
                return false;
            }
        } else if (!"login".equals(purpose)) {
            return false;
        }

        final String SQL_UPDATE_USER = """
                UPDATE user_m
                SET password = :password
                WHERE user_id = :user_id
                    AND enabled = true
                    AND EXISTS (
                        SELECT 1
                        FROM password_reset_token
                        WHERE user_id = :user_id
                            AND token_hash = :token_hash
                            AND purpose = :purpose
                            AND used = false
                            AND expires_at > NOW()
                    )
                """;

        userParams.put("password", passwordEncoder.encode(newRawPassword));
        userParams.put("token_hash", tokenHash);
        userParams.put("purpose", purpose);

        int updatedUsers = jdbc.update(SQL_UPDATE_USER, userParams);

        if (updatedUsers != 1) {
            return false;
        }

        final String SQL_CONSUME_TOKEN = """
                UPDATE password_reset_token
                SET used = true
                WHERE user_id = :user_id
                    AND token_hash = :token_hash
                    AND purpose = :purpose
                    AND used = false
                    AND expires_at > NOW()
                """;

        Map<String, Object> tokenParams = new HashMap<>();
        tokenParams.put("user_id", userId);
        tokenParams.put("token_hash", tokenHash);
        tokenParams.put("purpose", purpose);

        int consumedTokens = jdbc.update(SQL_CONSUME_TOKEN, tokenParams);
        if (consumedTokens != 1) {
            throw new IllegalStateException("再設定トークンを使用済みにできませんでした。");
        }
        return true;
    }

    /**
     * ユーザーIDから有効ユーザーを検索します。
     */
    public Optional<UserData> findEnabledUserByUserId(String userId) {

        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }

        final String SQL = """
                SELECT user_id, password, user_name, email, role, enabled
                FROM user_m
                WHERE user_id = :user_id
                    AND enabled = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId.trim());

        List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);

        if (rows.size() != 1) {
            return Optional.empty();
        }

        Map<String, Object> row = rows.get(0);

        return Optional.of(new UserData(
                (String) row.get("user_id"),
                "****",
                (String) row.get("user_name"),
                (String) row.get("email"),
                (String) row.get("role"),
                (boolean) row.get("enabled")));
    }

    public boolean user_mAdd(UserData userData) {
        final String SQL_INSERT_USER = """
                INSERT INTO user_m (user_id, password, user_name, email, role, enabled)
                VALUES (:user_id, :password, :user_name, :email, :role, :enabled)
                ON CONFLICT (user_id) DO NOTHING
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userData.user_id());
        params.put("password", passwordEncoder.encode(userData.password()));
        params.put("user_name", userData.user_name());
        params.put("email", userData.email());
        params.put("role", userData.role());
        params.put("enabled", userData.enabled());

        int insertedRows = jdbc.update(SQL_INSERT_USER, params);

        return insertedRows == 1;
    }

    /**
     * 管理画面用にパスワードを除いたユーザー一覧を取得します。
     */
    public List<ManagedUser> findManagedUsers() {
        final String SQL = """
                SELECT user_id, user_name, email, role, enabled
                FROM user_m
                ORDER BY role, user_id
                """;

        return jdbc.query(SQL, new HashMap<>(), (rs, rowNum) -> new ManagedUser(
                rs.getString("user_id"),
                rs.getString("user_name"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getBoolean("enabled")));
    }

    /**
     * 有効なユーザーのroleを取得します。
     */
    public String findEnabledRole(String user_id) {
        final String SQL = """
                SELECT role
                FROM user_m
                WHERE user_id = :user_id
                    AND enabled = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);

        List<String> roles = jdbc.query(SQL, params, (rs, rowNum) -> rs.getString("role"));
        return roles.stream().findFirst().orElse(null);
    }

    /**
     * 生徒・教師アカウントの有効状態を変更します。
     */
    public boolean updateManagedUserEnabled(String user_id, boolean enabled) {
        final String SQL = """
                UPDATE user_m
                SET enabled = :enabled
                WHERE user_id = :user_id
                    AND role IN ('STUDENT', 'TEACHER')
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("enabled", enabled);

        return jdbc.update(SQL, params) == 1;
    }

    /**
     * 現在有効なクラス情報を取得します。
     */
    public List<AssignedClass> findCurrentClasses() {
        final String SQL = """
                SELECT DISTINCT nendo, class_id
                FROM user_d
                WHERE is_current = TRUE
                ORDER BY nendo DESC, class_id
                """;

        return jdbc.query(SQL, new HashMap<>(), (rs, rowNum) -> new AssignedClass(
                rs.getInt("nendo"),
                rs.getString("class_id")));
    }

    /**
     * 指定年度・クラスが現在有効か確認します。
     */
    public boolean isCurrentClass(int nendo, String class_id) {
        final String SQL = """
                SELECT EXISTS (
                    SELECT 1
                    FROM user_d
                    WHERE nendo = :nendo
                        AND class_id = :class_id
                        AND is_current = TRUE
                )
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        return Boolean.TRUE.equals(jdbc.queryForObject(SQL, params, Boolean.class));
    }

    /**
     * 現在有効なクラスに所属している生徒情報を取得します。
     */
    public List<ClassStudent> findCurrentStudents(int nendo, String class_id) {
        final String SQL = """
                SELECT um.user_id, um.user_name, um.email, ud.syusseki, um.enabled
                FROM user_d ud
                INNER JOIN user_m um ON um.user_id = ud.user_id
                WHERE ud.nendo = :nendo
                    AND ud.class_id = :class_id
                    AND ud.is_current = TRUE
                    AND um.role = 'STUDENT'
                ORDER BY ud.syusseki NULLS LAST, um.user_id
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        return jdbc.query(SQL, params, (rs, rowNum) -> new ClassStudent(
                rs.getString("user_id"),
                rs.getString("user_name"),
                rs.getString("email"),
                rs.getInt("syusseki"),
                rs.getBoolean("enabled")));
    }

    /**
     * 指定されたユーザーが現在有効なクラスに割り当てられているか確認します。
     */
    public boolean hasCurrentAssignment(String user_id, int nendo, String class_id) {
        final String SQL = """
                SELECT EXISTS (
                    SELECT 1
                    FROM user_d
                    WHERE user_id = :user_id
                        AND nendo = :nendo
                        AND class_id = :class_id
                        AND is_current = TRUE
                )
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("nendo", nendo);
        params.put("class_id", class_id);
        return Boolean.TRUE.equals(jdbc.queryForObject(SQL, params, Boolean.class));
    }

    /**
     * ユーザーの有効なロールを取得し、対象ユーザーの更新をロックします。
     */
    public String findEnabledRoleForUpdate(String user_id) {
        final String SQL = """
                SELECT role
                FROM user_m
                WHERE user_id = :user_id
                    AND enabled = TRUE
                FOR UPDATE
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        List<String> roles = jdbc.query(SQL, params, (rs, rowNum) -> rs.getString("role"));
        return roles.stream().findFirst().orElse(null);
    }

    /**
     * user_dテーブルに新しいレコードを追加します。
     */
    public boolean user_dAdd(Ddata ddata) {
        final String SQL_INSERT_USER_D = """
                INSERT INTO user_d (user_id, nendo, class_id, syusseki, is_current)
                VALUES (:user_id, :nendo, :class_id, :syusseki, :is_current)
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", ddata.user_id());
        params.put("nendo", ddata.nendo());
        params.put("class_id", ddata.class_id());
        params.put("syusseki", ddata.syusseki());
        params.put("is_current", ddata.isCurrent());

        int insertedRows = jdbc.update(SQL_INSERT_USER_D, params);

        return insertedRows == 1;
    }

    /* ユーザーの詳細情報を取得する */
    public Ddata getDdata(String user_id) {
        final String SQL_SELECT_USER_D = """
                SELECT user_id, nendo, class_id, syusseki, is_current
                FROM user_d
                WHERE user_id = :user_id
                    AND is_current = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);

        List<Map<String, Object>> rows = jdbc.queryForList(SQL_SELECT_USER_D, params);

        if (rows.size() != 1) {
            return null;
        }

        Map<String, Object> row = rows.get(0);

        return new Ddata(
                (String) row.get("user_id"),
                ((int) row.get("nendo")),
                (String) row.get("class_id"),
                (int) row.get("syusseki"),
                (boolean) row.get("is_current"));
    }

    /**
     * ユーザーのroleを取得し、対象ユーザーの更新をロックします。
     */
    public String findRoleForUpdate(String user_id) {
        final String SQL = """
                SELECT role
                FROM user_m
                WHERE user_id = :user_id
                FOR UPDATE;
                            """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        List<Map<String, Object>> rows = jdbc.queryForList(SQL, params);

        if (rows.size() != 1) {
            return null;
        }

        return (String) rows.get(0).get("role");
    }

    /**
     * 生徒の現在の所属クラスをすべて無効化します。
     */
    public void endAllCurrentAssignments(String user_id) {
        final String SQL = """
                UPDATE user_d
                SET is_current = false
                WHERE user_id = :user_id
                    AND is_current = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);

        jdbc.update(SQL, params);
    }

    /**
     * 指定された年度・クラスの現在の担当を無効化します。
     */
    public void endCurrentAssignmentForClass(String user_id, String class_id) {
        final String SQL = """
                UPDATE user_d
                SET is_current = false
                WHERE user_id = :user_id
                    AND class_id = :class_id
                    AND is_current = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", user_id);
        params.put("class_id", class_id);

        jdbc.update(SQL, params);
    }

    /**
     * 新しい所属情報を追加するか、過去に同じ年度・クラスの行があれば再有効化します。
     */
    public void insertOrReactivateAssignment(Ddata newData) {
        final String SQL = """
                INSERT INTO user_d (user_id, nendo, class_id, syusseki, is_current)
                VALUES (:user_id, :nendo, :class_id, :syusseki, true)
                ON CONFLICT (user_id, nendo, class_id)
                DO UPDATE SET
                    syusseki = EXCLUDED.syusseki,
                    is_current = true
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", newData.user_id());
        params.put("nendo", newData.nendo());
        params.put("class_id", newData.class_id());
        params.put("syusseki", newData.syusseki());

        jdbc.update(SQL, params);
    }
}
