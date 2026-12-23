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
    ),
    (
        's20252026',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '築城悠人',
        '20252026-tsukushiroyuto@hcs.ac.jp',
        'STUDENT',
        TRUE
    ),
    (
        's20252012',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '松橋羚哉',
        '20252012-matsuhashireiya@hcs.ac.jp',
        'STUDENT',
        TRUE
    ),
    (
        's20252021',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '吉田琉花',
        '20252038-yoshidaruka@hcs.ac.jp',
        'STUDENT',
        TRUE
    ),
    (
        's20252019',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '森田陽向',
        '20252002-moritahinata@hcs.ac.jp',
        'STUDENT',
        TRUE
    ),
    (
        't20252026',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '築城悠人',
        '20252026-tsukushiroyuto@hcs.ac.jp',
        'TEACHER',
        TRUE
    ),
    (
        't20252012',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '松橋羚哉',
        '20252012-matsuhashireiya@hcs.ac.jp',
        'TEACHER',
        TRUE
    ),
    (
        't20252021',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '吉田琉花',
        '20252038-yoshidaruka@hcs.ac.jp',
        'TEACHER',
        TRUE
    ),
    (
        't20252019',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '森田陽向',
        '20252002-moritahinata@hcs.ac.jp',
        'TEACHER',
        TRUE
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
    ),
    (
        2026,
        's20252026',
        'J2A1',
        10,
        TRUE
    ),
    (
        2026,
        's20252012',
        'J2A1',
        11,
        TRUE
    ),
    (
        2026,
        's20252021',
        'J2A1',
        12,
        TRUE
    ),
    (
        2026,
        's20252019',
        'J2A1',
        13,
        TRUE
    ),
    (
        2026,
        't20252026',
        'J2A1',
        NULL,
        TRUE
    ),
    (
        2026,
        't20252012',
        'J2A1',
        NULL,
        TRUE
    ),
    (
        2026,
        't20252021',
        'J2A1',
        NULL,
        TRUE
    ),
    (
        2026,
        't20252019',
        'J2A1',
        NULL,
        TRUE
    )
ON CONFLICT DO NOTHING;

/* =========================================
課題ダミーデータ
========================================= */

/*

INSERT INTO
    task_m (
        nendo,
        class_id,
        kamoku,
        kadai_no,
        kadai_name
    )
VALUES 
    (2026, 'J2A1', 'Java', 1, 'Practice1'),
    (2026, 'J2A1', 'Java', 2, 'Practice2'),
    (2026, 'J2A1', 'Java', 3, 'Practice3'),
    (2026, 'J2A1', 'Java', 4, 'Practice4'),    
    (2026, 'J2A1', 'Java', 5, 'Practice5'),    
    (2026, 'J2A1', 'Java', 6, 'Practice6'),
    (2026, 'J2A1', 'Java', 7, 'Practice7'),
    (2026, 'J2A1', 'Java', 8, 'Practice8'),
    (2026, 'J2A1', 'Java', 9, 'Practice9'),    
    (2026, 'J2A1', 'Java', 10, 'Practice10'),
    (2026, 'J2A1', 'Java', 11, 'Practice11'),
    (2026, 'J2A1', 'Java', 12, 'Practice12'),
    (2026, 'J2A1', 'Java', 13, 'Practice13'),
    (2026, 'J2A1', 'Java', 14, 'Practice14'),    
    (2026, 'J2A1', 'Java', 15, 'Practice15'),

    (2026, 'J2A1', 'Python', 1, 'Practice1'),
    (2026, 'J2A1', 'Python', 2, 'Practice2'),
    (2026, 'J2A1', 'Python', 3, 'Practice3'),
    (2026, 'J2A1', 'Python', 4, 'Practice4'),    
    (2026, 'J2A1', 'Python', 5, 'Practice5'),  

    (2025, 'J2A1', 'Java', 1, 'Practice1'),
    (2025, 'J2A1', 'Java', 2, 'Practice2'),
    (2025, 'J2A1', 'Java', 3, 'Practice3'),

    (2025, 'J2A1', 'Python', 1, 'Practice1'),
    (2025, 'J2A1', 'Python', 2, 'Practice2'),
    (2025, 'J2A1', 'Python', 3, 'Practice3'), 



    (2026, 'J2A2', 'Java', 1, 'Practice1'),
    (2026, 'J2A2', 'Java', 2, 'Practice2'),
    (2026, 'J2A2', 'Java', 3, 'Practice3'),
    (2026, 'J2A2', 'Java', 4, 'Practice4'),    

    (2026, 'J2A2', 'SQL', 1, 'Practice1'),
    (2026, 'J2A2', 'SQL', 2, 'Practice2'),
    (2026, 'J2A2', 'SQL', 3, 'Practice3'),
    (2026, 'J2A2', 'SQL', 4, 'Practice4'),    

    (2025, 'J2A2', 'Java', 1, 'Practice1'),
    (2025, 'J2A2', 'Java', 2, 'Practice2'),
    (2025, 'J2A2', 'Java', 3, 'Practice3'),

    (2025, 'J2A2', 'SQL', 1, 'Practice1'),
    (2025, 'J2A2', 'SQL', 2, 'Practice2'),
    (2025, 'J2A2', 'SQL', 3, 'Practice3'), 



    (2026, 'J1A1', 'Java', 1, 'Practice1'),
    (2026, 'J1A1', 'Java', 2, 'Practice2'),
    (2026, 'J1A1', 'Java', 3, 'Practice3'),
    (2026, 'J1A1', 'Java', 4, 'Practice4'),    
    (2026, 'J1A1', 'Java', 5, 'Practice5'),    

    (2026, 'J1A1', 'Python', 1, 'Practice1'),
    (2026, 'J1A1', 'Python', 2, 'Practice2'),
    (2026, 'J1A1', 'Python', 3, 'Practice3'),
    (2026, 'J1A1', 'Python', 4, 'Practice4'),    
    (2026, 'J1A1', 'Python', 5, 'Practice5'),  

    (2025, 'J1A1', 'Java', 1, 'Practice1'),
    (2025, 'J1A1', 'Java', 2, 'Practice2'),
    (2025, 'J1A1', 'Java', 3, 'Practice3'),

    (2025, 'J1A1', 'Python', 1, 'Practice1'),
    (2025, 'J1A1', 'Python', 2, 'Practice2'),
    (2025, 'J1A1', 'Python', 3, 'Practice3'), 



    (2026, 'J1A2', 'Java', 1, 'Practice1'),
    (2026, 'J1A2', 'Java', 2, 'Practice2'),
    (2026, 'J1A2', 'Java', 3, 'Practice3'),
    (2026, 'J1A2', 'Java', 4, 'Practice4'),    

    (2026, 'J1A2', 'SQL', 1, 'Practice1'),
    (2026, 'J1A2', 'SQL', 2, 'Practice2'),
    (2026, 'J1A2', 'SQL', 3, 'Practice3'),
    (2026, 'J1A2', 'SQL', 4, 'Practice4'),    

    (2025, 'J1A2', 'Java', 1, 'Practice1'),
    (2025, 'J1A2', 'Java', 2, 'Practice2'),
    (2025, 'J1A2', 'Java', 3, 'Practice3'),

    (2025, 'J1A2', 'SQL', 1, 'Practice1'),
    (2025, 'J1A2', 'SQL', 2, 'Practice2'),
    (2025, 'J1A2', 'SQL', 3, 'Practice3')
ON CONFLICT DO NOTHING;

*/

/* =========================================
提出履歴ダミーデータ
========================================= */

/*

insert into
    task_k (
        user_id,
        task_id,
        submitted_at,
        result
    )
values 
    ('s00000001', 1, '2026-01-01 00:00:00', true)
ON CONFLICT DO NOTHING;

*/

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
    ),
    (
        's20252046',
        '$2a$10$upDb5x4NvBUgXjRLezpRpuJZKfrCiPufoPAHZjZzBRYE6QYZo3cwO',
        '検証男',
        'mailaddress',
        'TEACHER',
        TRUE
    ),
    ('s10000001', 'HYPERPASSWORD', '男1', 'HYPERMAILADDRESS', 'STUDENT', TRUE),
    ('s10000002', 'HYPERPASSWORD', '男2', 'HYPERMAILADDRESS', 'STUDENT', TRUE),
    ('s10000003', 'HYPERPASSWORD', '男3', 'HYPERMAILADDRESS', 'STUDENT', TRUE),
    ('s10000004', 'HYPERPASSWORD', '男4', 'HYPERMAILADDRESS', 'STUDENT', TRUE),
    ('s10000005', 'HYPERPASSWORD', '男5', 'HYPERMAILADDRESS', 'STUDENT', TRUE)
ON CONFLICT DO NOTHING;

INSERT INTO
    user_d
VALUES (
        2026,
        's20252046',
        'J2A1',
        14,
        TRUE
    ),
    (2026, 's10000001', 'J2A1', 51, TRUE),
    (2026, 's10000002', 'J2A1', 52, TRUE),
    (2026, 's10000003', 'J2A1', 53, TRUE),
    (2026, 's10000004', 'J2A1', 54, TRUE),
    (2026, 's10000005', 'J2A1', 55, TRUE)
ON CONFLICT DO NOTHING;