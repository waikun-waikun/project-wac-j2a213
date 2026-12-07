/* データ削除：INSERT文と逆順で記載する */
DELETE FROM task_k;

DELETE FROM task_m;

DELETE FROM user_d;

DELETE FROM user_m;

/* task_idの採番を1に戻す（DELETEだけでは採番が戻らないため） */
ALTER TABLE task_m ALTER COLUMN task_id RESTART WITH 1;

/* ユーザーマスタ（パスワードはSwackのテストデータと同じBCryptハッシュ） */
INSERT INTO
    user_m (
        user_id,
        password,
        user_name,
        email,
        role,
        enabled
    )
VALUES (
        't00000001',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '佐藤 明美',
        'akemi.sato@example.com',
        'TEACHER',
        TRUE
    ),
    (
        't00000002',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '伊藤 裕太',
        'yuta.ito@example.com',
        'TEACHER',
        TRUE
    ),
    (
        's00000001',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '高橋 真由子',
        'mayuko.takahashi@example.com',
        'STUDENT',
        TRUE
    ),
    (
        's00000002',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '田中 一郎',
        'ichiro.tanaka@example.com',
        'STUDENT',
        TRUE
    ),
    (
        's00000003',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '渡辺 美咲',
        'misaki.watanabe@example.com',
        'STUDENT',
        TRUE
    ),
    (
        's00000004',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '小林 拓也',
        'takuya.kobayashi@example.com',
        'STUDENT',
        TRUE
    ),
    (
        's00000005',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '山本 良平',
        'ryohei.yamamoto@example.com',
        'STUDENT',
        TRUE
    ),
    (
        's00000006',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '鈴木 花子',
        'hanako.suzuki@example.com',
        'STUDENT',
        TRUE
    ),
    -- 卒業生（匿名化済み）：氏名・メール・パスワードを消し、ログイン不可にした状態
    (
        's00000007',
        '!',
        '（削除済み）',
        'deleted-s00000007@invalid',
        'STUDENT',
        FALSE
    );

/* 年度別ユーザー情報 */
INSERT INTO
    user_d (
        nendo,
        user_id,
        class_id,
        syusseki,
        is_current
    )
VALUES
    -- 2026年度：生徒
    (
        2026,
        's00000001',
        'j2A1',
        1,
        TRUE
    ),
    (
        2026,
        's00000002',
        'j2A1',
        2,
        TRUE
    ),
    (
        2026,
        's00000003',
        'j2A2',
        1,
        TRUE
    ),
    (
        2026,
        's00000004',
        'j2A2',
        2,
        TRUE
    ),
    -- 進級した生徒：2025年度はj1A1、2026年度はj2A1
    (
        2025,
        's00000005',
        'j1A1',
        1,
        FALSE
    ),
    (
        2026,
        's00000005',
        'j2A1',
        3,
        TRUE
    ),
    -- 留年した生徒：2年続けてj2A1
    (
        2025,
        's00000006',
        'j2A1',
        4,
        FALSE
    ),
    (
        2026,
        's00000006',
        'j2A1',
        4,
        TRUE
    ),
    -- 卒業生：現在のデータはなし
    (
        2025,
        's00000007',
        'j2A1',
        5,
        FALSE
    ),
    -- 教師（出席番号なし）：t00000001は2クラスを同時に担当
    (
        2026,
        't00000001',
        'j2A1',
        NULL,
        TRUE
    ),
    (
        2026,
        't00000001',
        'j2A2',
        NULL,
        TRUE
    ),
    (
        2026,
        't00000002',
        'j1A1',
        NULL,
        TRUE
    ),
    (
        2025,
        't00000002',
        'j2A1',
        NULL,
        FALSE
    );

/* 課題マスタ（task_idは自動採番。DROP後の実行なら1から順に振られる） */
INSERT INTO
    task_m (
        nendo,
        class_id,
        kamoku,
        kadai_no,
        kadai_name
    )
VALUES (
        2026,
        'j2A1',
        'Java',
        1,
        'Practice1'
    ), -- task_id = 1
    (
        2026,
        'j2A1',
        'Java',
        2,
        'Practice2'
    ), -- task_id = 2
    (
        2026,
        'j2A1',
        'Python',
        1,
        'Practice1'
    ), -- task_id = 3
    (
        2026,
        'j2A2',
        'Java',
        1,
        'Practice1'
    ), -- task_id = 4
    (
        2026,
        'j2A2',
        'SQL',
        1,
        'Practice1'
    ), -- task_id = 5
    (
        2025,
        'j2A1',
        'Java',
        1,
        'Practice1'
    );
-- task_id = 6（昨年度の課題）

/* 課題提出結果（result: TRUE=〇, FALSE=×, NULL=判定待ち） */
INSERT INTO
    task_k (
        user_id,
        task_id,
        submitted_at,
        result
    )
VALUES (
        's00000001',
        1,
        '2026-04-20 10:15:00',
        TRUE
    ),
    (
        's00000001',
        2,
        '2026-05-11 16:40:00',
        NULL
    ), -- 判定待ち
    -- 再提出：1回目は×、再提出で〇
    (
        's00000002',
        1,
        '2026-04-20 11:02:00',
        FALSE
    ),
    (
        's00000002',
        1,
        '2026-04-27 09:30:00',
        TRUE
    ),
    (
        's00000002',
        3,
        '2026-05-12 13:20:00',
        TRUE
    ),
    (
        's00000003',
        4,
        '2026-04-21 15:00:00',
        TRUE
    ),
    (
        's00000004',
        4,
        '2026-04-22 08:45:00',
        FALSE
    ),
    (
        's00000004',
        5,
        '2026-05-13 17:10:00',
        NULL
    ), -- 判定待ち
    (
        's00000005',
        1,
        '2026-04-20 12:00:00',
        TRUE
    ),
    -- 留年した生徒：昨年度の提出と今年度の提出
    (
        's00000006',
        6,
        '2025-04-18 10:00:00',
        FALSE
    ),
    (
        's00000006',
        1,
        '2026-04-21 10:30:00',
        TRUE
    ),
    -- 卒業生の履歴
    (
        's00000007',
        6,
        '2025-04-18 11:00:00',
        TRUE
    );

INSERT INTO
    task_k (
        user_id,
        task_id,
        submitted_at,
        result,
        text,
        kekka
    )
VALUES (
        's00000001',
        1,
        '2026-04-20 12:00:00',
        TRUE,
        'じゅげむじゅげむごこうのすりきれかいじゃりすいぎょうの
  す
  い
  ぎ
  ょ
  う
  ま
  つ',
        'ちょーすけ！'
    );

INSERT INTO
    task_k (
        user_id,
        task_id,
        submitted_at,
        result
    )
VALUES (
        's00000001',
        1,
        '2026-04-20 10:15:00',
        TRUE
    ),
    (
        's00000001',
        2,
        '2026-05-11 16:40:00',
        NULL
    ), -- 判定待ち
    -- 再提出：1回目は×、再提出で〇
    (
        's00000002',
        1,
        '2026-04-20 11:02:00',
        FALSE
    ),
    (
        's00000002',
        1,
        '2026-04-27 09:30:00',
        TRUE
    ),
    (
        's00000002',
        3,
        '2026-05-12 13:20:00',
        TRUE
    ),
    (
        's00000003',
        4,
        '2026-04-21 15:00:00',
        TRUE
    ),
    (
        's00000004',
        4,
        '2026-04-22 08:45:00',
        FALSE
    ),
    (
        's00000004',
        5,
        '2026-05-13 17:10:00',
        NULL
    ), -- 判定待ち
    (
        's00000005',
        1,
        '2026-04-20 12:00:00',
        TRUE
    ),
    -- 留年した生徒：昨年度の提出と今年度の提出
    (
        's00000006',
        6,
        '2025-04-18 10:00:00',
        FALSE
    ),
    (
        's00000006',
        1,
        '2026-04-21 10:30:00',
        TRUE
    ),
    -- 卒業生の履歴
    (
        's00000007',
        6,
        '2025-04-18 11:00:00',
        TRUE
    );