/* =========================================
ユーザーダミーデータ
========================================= */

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
        'ADMIN',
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
    (
        's20252051',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '富樫 健太',
        '20252051-togashikenta@hcs.ac.jp',
        'STUDENT',
        TRUE
    ),
    (
        's00000007',
        '!',
        '（削除済み）',
        'deleted-s00000007@invalid',
        'STUDENT',
        FALSE
    )
ON CONFLICT DO NOTHING;

/* =========================================
年度別ユーザーダミーデータ
========================================= */

INSERT INTO
    user_d (
        nendo,
        user_id,
        class_id,
        syusseki,
        is_current
    )
VALUES (
        2026,
        's00000001',
        'J2A1',
        1,
        TRUE
    ),
    (
        2026,
        's00000002',
        'J2A1',
        2,
        TRUE
    ),
    (
        2026,
        's00000003',
        'J2A2',
        1,
        TRUE
    ),
    (
        2026,
        's00000004',
        'J2A2',
        2,
        TRUE
    ),
    (
        2025,
        's00000005',
        'J1A1',
        1,
        FALSE
    ),
    (
        2026,
        's00000005',
        'J2A1',
        3,
        TRUE
    ),
    (
        2025,
        's00000006',
        'J2A1',
        4,
        FALSE
    ),
    (
        2026,
        's00000006',
        'J2A1',
        4,
        TRUE
    ),
    (
        2025,
        's00000007',
        'J2A1',
        5,
        FALSE
    ),
    (
        2026,
        't00000001',
        'J2A1',
        NULL,
        TRUE
    ),
    (
        2026,
        't00000001',
        'J2A2',
        NULL,
        TRUE
    ),
    (
        2026,
        't00000002',
        'J1A1',
        NULL,
        TRUE
    ),
    (
        2025,
        't00000002',
        'J2A1',
        NULL,
        FALSE
    )
ON CONFLICT DO NOTHING;

/* =========================================
課題ダミーデータ
========================================= */


/* =========================================
提出履歴ダミーデータ
========================================= */

/* =========================================
模範解答ファイル
========================================= */

insert into
    user_m
values (
        's20252049',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '山角優輔',
        '20252049-yamazumiyusuke@hcs.ac.jp',
        'STUDENT',
        TRUE
    )
ON CONFLICT DO NOTHING;
