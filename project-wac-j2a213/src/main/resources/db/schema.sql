/* テーブル削除：CREATE文と逆順で記載する */
DROP TABLE IF EXISTS task_k;
DROP TABLE IF EXISTS task_m;
DROP TABLE IF EXISTS user_d;
DROP TABLE IF EXISTS user_m;

/* テーブル作成 */
CREATE TABLE user_m (
  user_id   VARCHAR(9) PRIMARY KEY,
  password  VARCHAR(100) NOT NULL,
  user_name VARCHAR(50) NOT NULL,
  email     VARCHAR(100) NOT NULL,
  role      VARCHAR(50) NOT NULL,
  enabled   BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE user_d (
  nendo      INTEGER NOT NULL,
  user_id    VARCHAR(9) NOT NULL REFERENCES user_m (user_id),
  class_id   VARCHAR(4) NOT NULL,
  syusseki   SMALLINT,
  is_current BOOLEAN NOT NULL,
  PRIMARY KEY (nendo, user_id, class_id)
);

CREATE UNIQUE INDEX uq_user_d_current ON user_d (user_id, class_id) WHERE is_current;

CREATE TABLE task_m (
  task_id  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nendo    INTEGER NOT NULL,
  class_id VARCHAR(4) NOT NULL,
  kamoku   VARCHAR(50) NOT NULL,
  kadai_no INTEGER NOT NULL,
  UNIQUE (nendo, class_id, kamoku, kadai_no)
);

CREATE TABLE task_k (
  user_id      VARCHAR(9) NOT NULL REFERENCES user_m (user_id),
  task_id      INTEGER NOT NULL REFERENCES task_m (task_id),
  submitted_at TIMESTAMP NOT NULL,
  result       BOOLEAN,  -- true=〇, false=×, null=判定待ち
  PRIMARY KEY (user_id, task_id, submitted_at)
);