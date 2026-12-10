/* テーブル・ビュー削除：CREATE文と逆順で記載する */
DROP VIEW IF EXISTS task_k_latest;

DROP TABLE IF EXISTS password_reset_token;

DROP TABLE IF EXISTS token;

DROP VIEW IF EXISTS task_k_latest;

DROP TABLE IF EXISTS task_k;

DROP TABLE IF EXISTS task_m;

DROP TABLE IF EXISTS user_d;

DROP TABLE IF EXISTS user_m;


/* ユーザーマスタ */
CREATE TABLE user_m (
    user_id VARCHAR(9) PRIMARY KEY,
    password VARCHAR(100) NOT NULL,
    user_name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

/* 年度別ユーザー情報（生徒・教師の所属クラス） */
CREATE TABLE user_d (
    nendo INTEGER NOT NULL,
    user_id VARCHAR(9) NOT NULL REFERENCES user_m (user_id),
    class_id VARCHAR(4) NOT NULL,
    syusseki SMALLINT, -- 教師は出席番号なし（NULL）
    is_current BOOLEAN NOT NULL,
    PRIMARY KEY (nendo, user_id, class_id)
);

/* 同じ人の同じクラスで「現在」が重複しないようにする */
CREATE UNIQUE INDEX uq_user_d_current ON user_d (user_id, class_id)
WHERE
    is_current;

/* 課題マスタ */
CREATE TABLE task_m (
    task_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nendo INTEGER NOT NULL,
    class_id VARCHAR(4) NOT NULL,
    kamoku VARCHAR(50) NOT NULL,
    kadai_no INTEGER NOT NULL,
    kadai_name VARCHAR(100) NOT NULL,
    UNIQUE (
        nendo,
        class_id,
        kamoku,
        kadai_no
    )
);

/* 課題提出結果（再提出の履歴をすべて残す） */
CREATE TABLE task_k (
    user_id VARCHAR(9) NOT NULL REFERENCES user_m (user_id),
    task_id INTEGER NOT NULL REFERENCES task_m (task_id),
    submitted_at TIMESTAMP NOT NULL,
    result BOOLEAN, -- true=〇, false=×, null=判定待ち
    text VARCHAR,
    kekka VARCHAR,
    PRIMARY KEY (
        user_id,
        task_id,
        submitted_at
    )
);

/* 最新の提出結果ビュー（生徒×課題ごとに、提出日時が一番新しい1行） */
CREATE VIEW task_k_latest AS
SELECT DISTINCT
    ON (user_id, task_id) user_id,
    task_id,
    submitted_at,
    result
FROM task_k
ORDER BY user_id, task_id, submitted_at DESC;

-- create TABLE token (
--     user_id VARCHAR(9) NOT NULL REFERENCES user_m (user_id),
--     expires_at TIMESTAMP NOT NULL,
--     token VARCHAR(100) NOT NULL,
--     PRIMARY KEY (user_id)
-- );

/* パスワード再設定用トークン（SHA-256ハッシュを保存） */
CREATE TABLE password_reset_token (
    user_id VARCHAR(9) PRIMARY KEY REFERENCES user_m (user_id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    -- トークンの有効期限（この日時を過ぎるとトークンは無効になる）
    expires_at TIMESTAMP NOT NULL,
    -- トークンが使用されたかどうか(使用→true, 未使用→false)
    used BOOLEAN NOT NULL DEFAULT FALSE, 
    -- トークンが作成された日時（デフォルトで現在時刻を設定）
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

DROP TABLE IF EXISTS code_tab;

CREATE TABLE code_tab (
    id BIGSERIAL PRIMARY KEY,
    target_id VARCHAR(64) NOT NULL,
    version INT NOT NULL,
    code_content TEXT NOT NULL,
    execution_result TEXT,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- 同一ID・同一バージョンの重複防止
    CONSTRAINT uq_target_version UNIQUE (target_id, version)
);

CREATE INDEX idx_code_tab_target_id ON code_tab (target_id);

