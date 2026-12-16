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
        'J2A1',
        'Java',
        1,
        'Practice1'
    ),
    (
        2026,
        'J2A1',
        'Java',
        2,
        'Practice2'
    ),
    (
        2026,
        'J2A1',
        'Python',
        1,
        'Practice1'
    ),
    (
        2026,
        'J2A2',
        'Java',
        1,
        'Practice1'
    ),
    (
        2026,
        'J2A2',
        'SQL',
        1,
        'Practice1'
    ),
    (
        2025,
        'J2A1',
        'Java',
        1,
        'Practice1'
    )
ON CONFLICT DO NOTHING;

/* =========================================
提出履歴ダミーデータ
========================================= */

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
    ),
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
    ),
    (
        's00000005',
        1,
        '2026-04-20 12:00:00',
        TRUE
    ),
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
    (
        's00000007',
        6,
        '2025-04-18 11:00:00',
        TRUE
    )
ON CONFLICT DO NOTHING;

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
        3,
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
    )
ON CONFLICT DO NOTHING;

/* =========================================
模範解答ファイル
========================================= */

INSERT INTO
    task_answer_file (
        answer_file_id,
        task_id,
        file_name,
        file_path,
        source_code
    )
VALUES (
        1,
        1,
        'Practice1_ans.java',
        'answers/2026/J2A1/Java/Practice1_ans.java',
        'import java.util.Scanner;

public class Practice1_ans {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = sc.nextInt();
        int b = sc.nextInt();
        System.out.println(a + b);
    }
}'
    ),
    (
        2,
        2,
        'Practice2_ans.java',
        'answers/2026/J2A1/Java/Practice2_ans.java',
        'import java.util.Scanner;

public class Practice2_ans {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = sc.nextInt();
        int b = sc.nextInt();
        int c = sc.nextInt();
        System.out.println(Math.max(a, Math.max(b, c)));
    }
}'
    ),
    (
        3,
        3,
        'Practice1_ans.py',
        'answers/2026/J2A1/Python/Practice1_ans.py',
        'a = int(input())
b = int(input())

print(a * b)
'
    ),
    (
        4,
        4,
        'Practice1_ans.java',
        'answers/2026/J2A2/Java/Practice1_ans.java',
        'import java.util.Scanner;
public class Practice1_ans {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();

        if (n % 2 == 0) {
            System.out.println("偶数");
        } else {
            System.out.println("奇数");
        }
    }
}'
    ),
    (
        5,
        5,
        'Practice1_ans.sql',
        'answers/2026/J2A2/SQL/Practice1_ans.sql',
        'SELECT employee_id, employee_name
FROM employee
WHERE department_id = 10
ORDER BY employee_id;
'
    ),
    (
        6,
        6,
        'Practice1_ans.java',
        'answers/2025/J2A1/Java/Practice1_ans.java',
        'import java.util.Scanner;

public class Practice1_ans {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int a = sc.nextInt();
        int b = sc.nextInt();
        System.out.println(a - b);
    }
}'
    )
ON CONFLICT DO NOTHING;

INSERT INTO
    task_testcase_set (answer_file_id, version)
VALUES (1, 1),
    (2, 1),
    (3, 1),
    (4, 1),
    (6, 1)
ON CONFLICT (answer_file_id, version) DO NOTHING;

/* =========================================
模範解答ファイルIDのシーケンス調整
========================================= */

SELECT setval(
        pg_get_serial_sequence(
            'task_answer_file', 'answer_file_id'
        ), (
            SELECT MAX(answer_file_id)
            FROM task_answer_file
        ), TRUE
    );

/* =========================================
模範解答のテストケース
========================================= */

/* answer_file_id = 1：足し算 */
INSERT INTO
    task_testcase (
        answer_file_id,
        testcase_set_id,
        args,
        stdin,
        expected_output,
        is_public,
        sort_order
    )
VALUES (
        1,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 1
                AND version = 1
        ),
        '[]',
        '3 5',
        '8',
        TRUE,
        1
    ),
    (
        1,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 1
                AND version = 1
        ),
        '[]',
        '10 20',
        '30',
        TRUE,
        2
    ),
    (
        1,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 1
                AND version = 1
        ),
        '[]',
        '-5 3',
        '-2',
        FALSE,
        3
    )
ON CONFLICT DO NOTHING;

/* answer_file_id = 2：3つの整数の最大値 */
INSERT INTO
    task_testcase (
        answer_file_id,
        testcase_set_id,
        args,
        stdin,
        expected_output,
        is_public,
        sort_order
    )
VALUES (
        2,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 2
                AND version = 1
        ),
        '[]',
        '3 8 5',
        '8',
        TRUE,
        1
    ),
    (
        2,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 2
                AND version = 1
        ),
        '[]',
        '10 2 7',
        '10',
        TRUE,
        2
    ),
    (
        2,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 2
                AND version = 1
        ),
        '[]',
        '-3 -1 -5',
        '-1',
        FALSE,
        3
    )
ON CONFLICT DO NOTHING;

/* answer_file_id = 3：Python・掛け算 */
INSERT INTO
    task_testcase (
        answer_file_id,
        testcase_set_id,
        args,
        stdin,
        expected_output,
        is_public,
        sort_order
    )
VALUES (
        3,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 3
                AND version = 1
        ),
        '[]',
        '3
4',
        '12',
        TRUE,
        1
    ),
    (
        3,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 3
                AND version = 1
        ),
        '[]',
        '5
0',
        '0',
        TRUE,
        2
    ),
    (
        3,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 3
                AND version = 1
        ),
        '[]',
        '-2
6',
        '-12',
        FALSE,
        3
    )
ON CONFLICT DO NOTHING;

/* answer_file_id = 4：偶数・奇数判定 */
INSERT INTO
    task_testcase (
        answer_file_id,
        testcase_set_id,
        args,
        stdin,
        expected_output,
        is_public,
        sort_order
    )
VALUES (
        4,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 4
                AND version = 1
        ),
        '[]',
        '4',
        '偶数',
        TRUE,
        1
    ),
    (
        4,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 4
                AND version = 1
        ),
        '[]',
        '7',
        '奇数',
        TRUE,
        2
    ),
    (
        4,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 4
                AND version = 1
        ),
        '[]',
        '0',
        '偶数',
        FALSE,
        3
    )
ON CONFLICT DO NOTHING;

/* answer_file_id = 6：2025年度・引き算 */
INSERT INTO
    task_testcase (
        answer_file_id,
        testcase_set_id,
        args,
        stdin,
        expected_output,
        is_public,
        sort_order
    )
VALUES (
        6,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 6
                AND version = 1
        ),
        '[]',
        '10 3',
        '7',
        TRUE,
        1
    ),
    (
        6,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 6
                AND version = 1
        ),
        '[]',
        '5 10',
        '-5',
        TRUE,
        2
    ),
    (
        6,
        (
            SELECT testcase_set_id
            FROM task_testcase_set
            WHERE
                answer_file_id = 6
                AND version = 1
        ),
        '[]',
        '0 0',
        '0',
        FALSE,
        3
    )
ON CONFLICT DO NOTHING;

UPDATE task_k tk
SET
    testcase_set_id = (
        SELECT ts.testcase_set_id
        FROM
            task_testcase_set ts
            JOIN task_answer_file af ON af.answer_file_id = ts.answer_file_id
        WHERE
            af.task_id = tk.task_id
        ORDER BY ts.version DESC, ts.testcase_set_id DESC
        LIMIT 1
    )
WHERE
    tk.testcase_set_id IS NULL
    AND EXISTS (
        SELECT 1
        FROM
            task_testcase_set ts
            JOIN task_answer_file af ON af.answer_file_id = ts.answer_file_id
        WHERE
            af.task_id = tk.task_id
    );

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

INSERT INTO
    code_tab (
        target_id,
        version,
        code_content,
        execution_result
    )
VALUES (
        '2026_j2a1_1_Python_task1',
        1,
        'a = int(input())
b = int(input())
print(a + b)',
        '["7", "5", "4"]'
    )
ON CONFLICT (target_id, version) DO NOTHING;

INSERT INTO
    code_tab (
        target_id,
        version,
        code_content,
        execution_result
    )
VALUES (
        '2026_j2a1_1_Python_task1',
        2,
        'a = int(input())
b = int(input())
print(a * b)',
        '["12", "0", "-12"]'
    )
ON CONFLICT (target_id, version) DO NOTHING;