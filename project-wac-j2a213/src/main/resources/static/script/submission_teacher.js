const classList = document.getElementById('class-list');
const subjectList = document.getElementById('subject-list');
const taskList = document.getElementById('task-list');

const classListItems = document.querySelectorAll('.class-list li');

const modal = document.getElementById('Modal');
const modalTitle = document.getElementById('modalTitle');
const closeModalBtn = document.getElementById('closeModalBtn');

const orderModeButton = document.getElementById('task-order-mode-btn');
const orderControls = document.getElementById('task-order-controls');
const nameSortButton = document.getElementById('task-name-sort-btn');
const orderSaveButton = document.getElementById('task-order-save-btn');
const orderCancelButton = document.getElementById('task-order-cancel-btn');

let tasksValueValue = {};
let membersValueValue = [];

let className;
let subjectName;
let taskName;
let studentNumber;

let orderMode = false;
let originalTaskOrder = [];
let draggedTaskItem = null;

document.addEventListener('DOMContentLoaded', () => {
    if (classListItems.length >= 1) {
        classListItems[0].id = 'active1';
        selectClass(classListItems[0]);
    }
});

/* クラスごとに科目をまとめる */
const subGrouped = subs.reduce((acc, item) => {
    const key = item.class_id;

    if (!acc[key]) {
        acc[key] = [];
    }

    acc[key].push(item);

    return acc;
}, {});

/* クラス・科目ごとに課題をまとめる */
const taskGrouped = tasks.reduce((acc, item) => {
    const key1 = item.class_id;
    const key2 = item.kamoku;

    if (!acc[key1]) {
        acc[key1] = {};
    }

    if (!acc[key1][key2]) {
        acc[key1][key2] = [];
    }

    acc[key1][key2].push(item);

    return acc;
}, {});

/* クラスごとに生徒をまとめる */
const memberGrouped = members.reduce((acc, item) => {
    const key = item.class_id;

    if (!acc[key]) {
        acc[key] = [];
    }

    acc[key].push(item);

    return acc;
}, {});

/* クラス選択 */
classListItems.forEach((li) => {
    li.onclick = () => {
        selectClass(li);
    };
});

function selectClass(selectedClass) {

    if (orderMode) {
        alert('表示順設定モードを終了してからクラスを変更してください。');
        return;
    }

    classListItems.forEach((item) => {
        item.removeAttribute('id');
    });

    selectedClass.id = 'active1';

    className = selectedClass.textContent.trim();

    tasksValueValue = taskGrouped[className] || {};
    membersValueValue = memberGrouped[className] || [];

    subListSet(className);
}

/* 科目一覧 */
function subListSet(classId) {

    subjectList.innerHTML = '';
    taskList.innerHTML = '';

    const subjects = subGrouped[classId] || [];

    subjects.forEach(item => {
        const li = document.createElement('li');
        li.textContent = item.kamoku;

        subjectList.appendChild(li);
    });

    const subListItems = document.querySelectorAll('.subject-list li');

    subListItems.forEach((li) => {
        li.onclick = () => {

            if (orderMode) {
                alert('表示順設定モードを終了してから科目を変更してください。');
                return;
            }

            if (li.textContent === '未設定') {
                alert('設定されてないよ');
            } else {

                subListItems.forEach((item) => {
                    item.removeAttribute('id');
                });

                li.id = 'active2';

                subjectName = li.textContent;

                taskListSet(subjectName);
            }
        };
    });
}

/* 課題一覧 */
function taskListSet(selectedSubject) {

    taskList.innerHTML = '';

    const taskItems = tasksValueValue[selectedSubject] || [];

    taskItems.forEach(item => {

        const li = document.createElement('li');

        li.textContent = item.kadai_name;

        // DB保存に使用する課題ID
        li.dataset.taskId = item.task_id;

        taskList.appendChild(li);
    });

    const taskListItems = document.querySelectorAll('.task-list li');

    taskListItems.forEach((li) => {

        li.onclick = () => {

            // 表示順設定モード中は生徒一覧を開かない
            if (orderMode) {
                return;
            }

            if (li.textContent === '未設定') {
                alert('設定されてないよ');
                return;
            }

            const previousActiveTask = document.getElementById('active3');

            if (previousActiveTask) {
                previousActiveTask.removeAttribute('id');
            }

            li.id = 'active3';

            className = document.getElementById('active1').textContent.trim();
            subjectName = document.getElementById('active2').textContent;
            taskName = li.textContent;

            renderStudentGrid(membersValueValue.length, 10);
            cellEventSet();

            const titleText =
                className + ' ' +
                subjectName + ' ' +
                taskName;

            modalTitle.textContent = titleText;

            modal.showModal();
        };
    });

    if (orderMode) {
        enableTaskDragAndDrop();
    }

    taskList.scrollTop = 0;
}

/* 生徒一覧モーダルを閉じる */
closeModalBtn.addEventListener('click', () => {
    if (document.getElementById('active3')) {
        document.getElementById('active3').removeAttribute('id');
    }

    modal.close();
});

modal.addEventListener('click', (event) => {
    if (event.target === modal) {
        if (document.getElementById('active3')) {
            document.getElementById('active3').removeAttribute('id');
        }

        modal.close();
    }
});

/* =====================================================
   課題の表示順設定
===================================================== */

/* 表示順設定モード開始 */
orderModeButton.addEventListener('click', () => {

    if (!document.getElementById('active1')) {
        alert('クラスを選択してください。');
        return;
    }

    if (!document.getElementById('active2')) {
        alert('科目を選択してから表示順を変更してください。');
        return;
    }

    if (modal.open) {
        modal.close();
    }

    subjectName = document.getElementById('active2').textContent;
    className = document.getElementById('active1').textContent.trim();

    const currentItems = Array.from(taskList.querySelectorAll('li'));

    if (currentItems.length === 0) {
        alert('並べ替える課題がありません。');
        return;
    }

    // キャンセル時に戻すため、現在の課題ID順を保存
    originalTaskOrder = currentItems.map(item => item.dataset.taskId);

    orderMode = true;

    orderModeButton.hidden = true;
    orderControls.hidden = false;

    taskList.classList.add('order-mode');

    enableTaskDragAndDrop();
});

/* 表示順設定モード終了 */
function exitOrderMode() {

    orderMode = false;
    draggedTaskItem = null;

    taskList.classList.remove('order-mode');

    orderModeButton.hidden = false;
    orderControls.hidden = true;

    taskListSet(subjectName);
}

/* ドラッグ＆ドロップを有効化 */
function enableTaskDragAndDrop() {

    const items = taskList.querySelectorAll('li');

    items.forEach(item => {

        item.draggable = true;
        item.classList.add('draggable-task');

        item.addEventListener('dragstart', (event) => {

            if (!orderMode) {
                event.preventDefault();
                return;
            }

            draggedTaskItem = item;

            item.classList.add('dragging');

            event.dataTransfer.effectAllowed = 'move';
            event.dataTransfer.setData('text/plain', item.dataset.taskId);
        });

        item.addEventListener('dragover', (event) => {

            if (!orderMode || !draggedTaskItem || draggedTaskItem === item) {
                return;
            }

            event.preventDefault();

            const rect = item.getBoundingClientRect();
            const middle = rect.top + rect.height / 2;

            if (event.clientY < middle) {
                taskList.insertBefore(draggedTaskItem, item);
            } else {
                taskList.insertBefore(draggedTaskItem, item.nextSibling);
            }
        });

        item.addEventListener('drop', (event) => {
            if (orderMode) {
                event.preventDefault();
            }
        });

        item.addEventListener('dragend', () => {

            item.classList.remove('dragging');

            draggedTaskItem = null;
        });
    });
}

/* 名前昇順ソート */
nameSortButton.addEventListener('click', () => {

    if (!orderMode) {
        return;
    }

    const items = Array.from(taskList.querySelectorAll('li'));

    items.sort((a, b) => {
        return a.textContent.trim().localeCompare(
            b.textContent.trim(),
            'ja',
            {
                numeric: true,
                sensitivity: 'base'
            }
        );
    });

    items.forEach(item => {
        taskList.appendChild(item);
    });
});

/* 課題順序を保存 */
orderSaveButton.addEventListener('click', async () => {

    if (!orderMode) {
        return;
    }

    const taskIds = Array.from(taskList.querySelectorAll('li'))
        .map(item => Number(item.dataset.taskId));

    if (taskIds.length === 0 || taskIds.some(id => !Number.isInteger(id) || id < 1)) {
        alert('課題IDを取得できませんでした。画面を再読み込みしてください。');
        return;
    }

    const nendo = Number(currentNendo);

    if (!Number.isInteger(nendo) || nendo < 1) {
        alert('年度を取得できませんでした。画面を再読み込みしてください。');
        return;
    }

    orderSaveButton.disabled = true;
    orderCancelButton.disabled = true;
    nameSortButton.disabled = true;

    try {

        const response = await fetch('/api/tasks/order', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            credentials: 'same-origin',
            body: JSON.stringify({
                nendo: nendo,
                classId: className,
                subject: subjectName,
                taskIds: taskIds
            })
        });

        const data = await response.json();

        if (!response.ok || !data.success) {
            throw new Error(data.message || '課題の表示順を保存できませんでした。');
        }

        // 画面側の課題データも保存後の順番に合わせる
        const currentTasks = tasksValueValue[subjectName] || [];

        const taskMap = new Map(
            currentTasks.map(task => [String(task.task_id), task])
        );

        const reorderedTasks = taskIds
            .map(id => taskMap.get(String(id)))
            .filter(task => task !== undefined);

        reorderedTasks.forEach((task, index) => {
            task.kadai_no = index + 1;
        });

        tasksValueValue[subjectName] = reorderedTasks;

        alert(data.message || '課題の表示順を保存しました。');

        exitOrderMode();

    } catch (error) {

        console.error('課題順序保存エラー:', error);

        alert(error.message || '課題の表示順を保存できませんでした。');

    } finally {

        orderSaveButton.disabled = false;
        orderCancelButton.disabled = false;
        nameSortButton.disabled = false;
    }
});

/* 変更をキャンセル */
orderCancelButton.addEventListener('click', () => {

    if (!orderMode) {
        return;
    }

    const taskMap = new Map(
        Array.from(taskList.querySelectorAll('li'))
            .map(item => [item.dataset.taskId, item])
    );

    // 保存前の順番に戻す
    originalTaskOrder.forEach(taskId => {

        const item = taskMap.get(taskId);

        if (item) {
            taskList.appendChild(item);
        }
    });

    exitOrderMode();
});

/* =====================================================
   提出結果・生徒一覧
===================================================== */

function getResult(list, classId, kamoku, kadaiName, userId) {

    const target = list.find(item =>
        item.class_id === classId &&
        item.kamoku === kamoku &&
        item.kadai_name === kadaiName &&
        item.user_id === userId
    );

    return target?.result;
}

function renderStudentGrid(studentCount, columnsPerRow = 10) {

    const gridContainer = document.getElementById('student-grid');

    gridContainer.innerHTML = '';

    const totalCells =
        Math.ceil((studentCount + 1) / columnsPerRow) * columnsPerRow;

    const fragment = document.createDocumentFragment();

    for (let i = 1; i <= totalCells; i++) {

        const cell = document.createElement('div');

        if (i <= studentCount) {

            cell.className = 'student-cell';

            const numFormatted = String(i).padStart(2, '0');
            const name = membersValueValue[i - 1].user_name;

            studentNumber = String(numFormatted);

            const userId = membersValueValue[i - 1].user_id;

            const resultman = getResult(
                results,
                className,
                subjectName,
                taskName,
                userId
            );

            let content = '未提出';

            if (resultman === null) {
                content = '判定待ち';
            } else if (resultman === true) {
                content = '○';
            } else if (resultman === false) {
                content = '×';
            }

            cell.innerHTML = `
                <span class="student-number">${studentNumber + '_' + name}</span>
                <div class="cell-content">${content}</div>
                <p class="userId" hidden>${userId}</p>
                <p class="studentNumber" hidden>${studentNumber}</p>
            `;

        } else {

            cell.className = 'student-cell empty-cell';
        }

        fragment.appendChild(cell);
    }

    gridContainer.appendChild(fragment);
}

function cellEventSet() {

    const studentCellItems = document.querySelectorAll('.student-cell');

    studentCellItems.forEach((cell) => {

        cell.onclick = () => {

            if (cell.querySelector('.studentNumber')) {

                const yearText =
                    document.getElementById('current-nendo').textContent;

                const formattedTaskNo = subjectName + '_' + taskName;

                sessionStorage.setItem('active3Data', className);

                sessionStorage.setItem(
                    'studentNumberData',
                    cell.querySelector('.studentNumber').textContent
                );

                sessionStorage.setItem('active2Data', formattedTaskNo);
                sessionStorage.setItem('active4Data', yearText);

                location.href = '/teacherResult';
            }
        };
    });
}