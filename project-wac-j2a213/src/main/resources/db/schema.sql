
/* =========================================
   既存VIEW・テーブルの削除
   ========================================= */

DROP VIEW IF EXISTS task_k_latest;

-- 子テーブルから削除
DROP TABLE IF EXISTS task_testcase;
DROP TABLE IF EXISTS task_answer_file;

-- task_m・user_mを参照するテーブル
DROP TABLE IF EXISTS task_k;
DROP TABLE IF EXISTS password_reset_token;
DROP TABLE IF EXISTS token;

-- 親テーブル
DROP TABLE IF EXISTS task_m;
DROP TABLE IF EXISTS user_d;
DROP TABLE IF EXISTS user_m;


/* =========================================
   テーブル作成
   ========================================= */

/* ユーザーマスタ */
CREATE TABLE user_m (
    user_id VARCHAR(9) PRIMARY KEY,
    password VARCHAR(100) NOT NULL,
    user_name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

/* 年度別ユーザー情報 */
CREATE TABLE user_d (
    nendo INTEGER NOT NULL,
    user_id VARCHAR(9) NOT NULL REFERENCES user_m(user_id),
    class_id VARCHAR(4) NOT NULL,
    syusseki SMALLINT,
    is_current BOOLEAN NOT NULL,
    PRIMARY KEY (nendo, user_id, class_id)
);

CREATE UNIQUE INDEX uq_user_d_current
ON user_d (user_id, class_id)
WHERE is_current;

/* 課題マスタ */
CREATE TABLE task_m (
    task_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nendo INTEGER NOT NULL,
    class_id VARCHAR(4) NOT NULL,
    kamoku VARCHAR(50) NOT NULL,
    kadai_no INTEGER NOT NULL,
    kadai_name VARCHAR(100) NOT NULL,
    deadline_at TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMP,
    UNIQUE (nendo, class_id, kamoku, kadai_no)
);

/* 課題解答ファイル */
CREATE TABLE task_answer_file (
    task_id INTEGER NOT NULL REFERENCES task_m(task_id),
    file_name VARCHAR(255) NOT NULL,
    file_path TEXT NOT NULL,
    source_code TEXT NOT NULL,
    PRIMARY KEY (task_id, file_name)
);

/* 課題テストケース */
CREATE TABLE task_testcase (
    case_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    task_id INTEGER NOT NULL REFERENCES task_m(task_id),
    args JSONB NOT NULL DEFAULT '[]'::jsonb,
    stdin TEXT NOT NULL DEFAULT '',
    expected_output TEXT NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 1,
    UNIQUE (task_id, sort_order),
    CHECK (sort_order BETWEEN 1 AND 5),
    CHECK (jsonb_typeof(args) = 'array')
);

/* 課題提出結果 */
CREATE TABLE task_k (
    user_id VARCHAR(9) NOT NULL REFERENCES user_m(user_id),
    task_id INTEGER NOT NULL REFERENCES task_m(task_id),
    submitted_at TIMESTAMP NOT NULL,
    result BOOLEAN,
    text VARCHAR,
    kekka VARCHAR,
    PRIMARY KEY (user_id, task_id, submitted_at)
);

/* パスワード再設定トークン */
CREATE TABLE password_reset_token (
    user_id VARCHAR(9) PRIMARY KEY
        REFERENCES user_m(user_id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);


/* =========================================
   最新の提出結果ビュー
   ========================================= */

CREATE VIEW task_k_latest AS
SELECT DISTINCT ON (user_id, task_id)
    user_id,
    task_id,
    submitted_at,
    result
FROM task_k
ORDER BY user_id, task_id, submitted_at DESC;
