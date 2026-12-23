document.addEventListener('DOMContentLoaded', () => {
    const classList = document.getElementById('class-list');
    const subjectList = document.getElementById('subject-list');
    const taskList = document.getElementById('task-list');
    const classListItems = document.querySelectorAll('.class-list li');

    const modal = document.getElementById('Modal');
    const modalTitle = document.getElementById('modalTitle');
    const closeModalBtn = document.getElementById('closeModalBtn');

    let tasksValueValue = {};
    let membersValueValue = [];
    let className = '';
    let subjectName = '';
    let taskName = '';
    let studentNumber = '';

    // データのグループ化（未定義対策として空配列をフォールバック）
    const safeSubs = typeof subs !== 'undefined' ? subs : [];
    const safeTasks = typeof tasks !== 'undefined' ? tasks : [];
    const safeMembers = typeof members !== 'undefined' ? members : [];
    const safeResults = typeof results !== 'undefined' ? results : [];

    const subGrouped = safeSubs.reduce((acc, item) => {
        const key = item.class_id;
        if (!acc[key]) acc[key] = [];
        acc[key].push(item);
        return acc;
    }, {});

    const taskGrouped = safeTasks.reduce((acc, item) => {
        const key1 = item.class_id;
        const key2 = item.kamoku;
        if (!acc[key1]) acc[key1] = {};
        if (!acc[key1][key2]) acc[key1][key2] = [];
        acc[key1][key2].push(item);
        return acc;
    }, {});

    const memberGrouped = safeMembers.reduce((acc, item) => {
        const key = item.class_id;
        if (!acc[key]) acc[key] = [];
        acc[key].push(item);
        return acc;
    }, {});

    // モーダルを閉じる処理（重複登録を防ぐため外に出す）
    function closeModal() {
        const active3 = document.getElementById('active3');
        if (active3) {
            active3.removeAttribute('id');
        }
        if (modal && modal.open) {
            modal.close();
        }
    }

    if (closeModalBtn) {
        closeModalBtn.addEventListener('click', closeModal);
    }

    if (modal) {
        modal.addEventListener('click', (event) => {
            // dialog自体の外側（backdrop）がクリックされた場合のみ閉じる
            const rect = modal.getBoundingClientRect();
            const isInDialog = (
                rect.top <= event.clientY &&
                event.clientY <= rect.top + rect.height &&
                rect.left <= event.clientX &&
                event.clientX <= rect.left + rect.width
            );
            if (!isInDialog) {
                closeModal();
            }
        });
    }

    // クラス選択イベント設定
    classListItems.forEach((li) => {
        li.onclick = () => {
            selectClass(li);
        };
    });

    // 初期選択
    if (classListItems.length >= 1) {
        classListItems[0].id = 'active1';
        selectClass(classListItems[0]);
    }

    function selectClass(selectedClass) {
        classListItems.forEach((item) => {
            item.removeAttribute('id');
        });
        selectedClass.id = 'active1';
        className = selectedClass.textContent.trim();
        tasksValueValue = taskGrouped[className] || {};
        membersValueValue = memberGrouped[className] || [];
        subListSet(className);
    }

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
                if (li.textContent.trim() === '未設定') {
                    alert("設定されてないよ");
                } else {
                    subListItems.forEach((item) => {
                        item.removeAttribute('id');
                    });
                    li.id = 'active2';
                    taskListSet(li.textContent.trim());
                }
            };
        });
    }

    function taskListSet(selectedSubject) {
        taskList.innerHTML = '';

        const taskitems = tasksValueValue[selectedSubject] || [];

        taskitems.forEach(item => {
            const li = document.createElement('li');
            li.textContent = item.kadai_name;
            taskList.appendChild(li);
        });

        const taskListItems = document.querySelectorAll('.task-list li');

        taskListItems.forEach((li) => {
            li.onclick = () => {
                if (li.textContent.trim() === '未設定') {
                    alert("設定されてないよ");
                } else {
                    taskListItems.forEach((item) => {
                        item.removeAttribute('id');
                    });
                    li.id = 'active3';

                    const active1El = document.getElementById('active1');
                    const active2El = document.getElementById('active2');

                    className = active1El ? active1El.textContent.trim() : '';
                    subjectName = active2El ? active2El.textContent.trim() : '';
                    taskName = li.textContent.trim();

                    renderStudentGrid(membersValueValue.length, 10);
                    cellEventSet();

                    if (modalTitle) {
                        modalTitle.textContent = `${className} / ${subjectName} / ${taskName}`;
                    }

                    if (modal && !modal.open) {
                        modal.showModal();
                    }
                }
            };
        });

        taskList.scrollTop = 0;
    }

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
        if (!gridContainer) return;
        gridContainer.innerHTML = '';

        const totalCells = Math.ceil((studentCount + 1) / columnsPerRow) * columnsPerRow;
        const fragment = document.createDocumentFragment();

        for (let i = 1; i <= totalCells; i++) {
            const cell = document.createElement('div');

            if (i <= studentCount) {
                cell.className = 'student-cell';
                const numFormatted = String(i).padStart(2, '0');
                const name = membersValueValue[i - 1].user_name;
                studentNumber = String(numFormatted);
                const userId = membersValueValue[i - 1].user_id;

                console.log(safeResults);

                const resultman = getResult(
                    safeResults,
                    className,
                    subjectName,
                    taskName,
                    userId
                );

                let content = "未提出";
                let statusClass = "status-unsubmitted";

                if (resultman === null) {
                    content = "判定待ち";
                    statusClass = "status-pending";
                } else if (resultman === true) {
                    content = "○";
                    statusClass = "status-pass";
                } else if (resultman === false) {
                    content = "×";
                    statusClass = "status-fail";
                }

                cell.classList.add(statusClass);
                cell.innerHTML = `
                    <span class="student-number">${studentNumber}_${name}</span>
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
                const studentNumEl = cell.querySelector('.studentNumber');
                if (studentNumEl) {
                    const currentNendoEl = document.getElementById('current-nendo');
                    const yearText = currentNendoEl ? currentNendoEl.textContent.trim() : '';
                    const formattedTaskNo = `${subjectName}_${taskName}`;

                    sessionStorage.setItem('active3Data', className);
                    sessionStorage.setItem('studentNumberData', studentNumEl.textContent);
                    sessionStorage.setItem('active2Data', formattedTaskNo);
                    sessionStorage.setItem('active4Data', yearText);

                    location.href = '/teacherResult';
                }
            };
        });
    }
});
