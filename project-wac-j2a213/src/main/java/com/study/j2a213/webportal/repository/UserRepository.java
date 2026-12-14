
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

    public record PasswordResetTokenRecord(
            String userId,
            String tokenHash,
            LocalDateTime expiresAt,
            boolean used) {
    }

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
            LocalDateTime expiresAt) {

        final String SQL = """
                INSERT INTO password_reset_token
                    (user_id, token_hash, expires_at, used, created_at)
                VALUES
                    (:user_id, :token_hash, :expires_at, false, NOW())
                ON CONFLICT (user_id) DO UPDATE
                SET token_hash = EXCLUDED.token_hash,
                    expires_at = EXCLUDED.expires_at,
                    used = false,
                    created_at = NOW()
                """;

        Map<String, Object> params = new HashMap<>();
        params.put("user_id", userId);
        params.put("token_hash", tokenGenerator.sha256Hex(rawToken));
        params.put("expires_at", Timestamp.valueOf(expiresAt));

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
                SELECT user_id, token_hash, expires_at, used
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
                (boolean) row.get("used")));
    }

    /**
     * パスワードを更新し、トークンを使用済みにします。
     */
    public boolean updatePasswordAndConsumeToken(
            String userId,
            String rawToken,
            String newRawPassword) {

        String tokenHash = tokenGenerator.sha256Hex(rawToken);
        String bcryptHash = passwordEncoder.encode(newRawPassword);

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
                        AND used = false
                        AND expires_at > NOW()
                  )
                """;

        Map<String, Object> userParams = new HashMap<>();
        userParams.put("user_id", userId);
        userParams.put("password", bcryptHash);
        userParams.put("token_hash", tokenHash);

        int updatedUsers = jdbc.update(SQL_UPDATE_USER, userParams);

        if (updatedUsers != 1) {
            return false;
        }

        final String SQL_CONSUME_TOKEN = """
                UPDATE password_reset_token
                SET used = true
                WHERE user_id = :user_id
                  AND token_hash = :token_hash
                """;

        Map<String, Object> tokenParams = new HashMap<>();
        tokenParams.put("user_id", userId);
        tokenParams.put("token_hash", tokenHash);

        return jdbc.update(SQL_CONSUME_TOKEN, tokenParams) == 1;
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

    public boolean user_dAdd(Ddata ddata) {
        final String SQL_INSERT_USER_D = """
                INSERT INTO user_d (user_id, nendo, class_id, is_current)
                VALUES (:user_id, :nendo, :class_id, :is_current)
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
}
