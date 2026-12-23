document.addEventListener('DOMContentLoaded', () => {
    const classList = document.getElementById('class-list');
    const subjectList = document.getElementById('subject-list');
    const taskList = document.getElementById('task-list');
    const classListItems = document.querySelectorAll('.class-list li');

    const modal = document.getElementById('Modal');
    const modalTitle = document.getElementById('modalTitle');
    const modalSubBadge = document.getElementById('modalSubBadge');
    const closeModalBtn = document.getElementById('closeModalBtn');

    let tasksValueValue = {};
    let membersValueValue = [];
    let className = '';
    let subjectName = '';
    let taskName = '';
    let studentNumber = '';

    // データの安全化
    const safeSubs = Array.isArray(subs) ? subs : [];
    const safeTasks = Array.isArray(tasks) ? tasks : [];
    const safeMembers = Array.isArray(members) ? members : [];
    const safeResults = Array.isArray(results) ? results : [];

    // クラスごとの科目グループ化
    const subGrouped = safeSubs.reduce((acc, item) => {
        const key = item.class_id;
        if (!acc[key]) acc[key] = [];
        acc[key].push(item);
        return acc;
    }, {});

    // クラス・科目ごとの課題グループ化
    const taskGrouped = safeTasks.reduce((acc, item) => {
        const key1 = item.class_id;
        const key2 = item.kamoku;
        if (!acc[key1]) acc[key1] = {};
        if (!acc[key1][key2]) acc[key1][key2] = [];
        acc[key1][key2].push(item);
        return acc;
    }, {});

    // クラスごとの生徒グループ化
    const memberGrouped = safeMembers.reduce((acc, item) => {
        const key = item.class_id;
        if (!acc[key]) acc[key] = [];
        acc[key].push(item);
        return acc;
    }, {});

    // safeResults を検索用オブジェクトに変換
    const resultMap = safeResults.reduce((acc, item) => {
        const key = item.class_id + '||' + item.kamoku + '||' + item.kadai_name + '||' + item.user_id;
        acc[key] = item.result;
        return acc;
    }, {});

    // モーダルを閉じる処理
    function closeModal() {
        const active3 = document.getElementById('active3');
        if (active3) {
            active3.removeAttribute('id');
        }
        if (modal) {
            modal.classList.remove('modal-wide');
            if (modal.open) {
                modal.close();
            }
        }
        if (modalSubBadge) {
            modalSubBadge.hidden = true;
        }
    }

    if (closeModalBtn) {
        closeModalBtn.addEventListener('click', closeModal);
    }

    if (modal) {
        modal.addEventListener('click', (event) => {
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
                const clickedSubject = li.textContent.trim();
                if (clickedSubject === '未設定') {
                    alert("設定されてないよ");
                    return;
                }

                // すでに活性状態(#active2)の科目が再クリックされた場合 → マトリクス表モーダルを表示
                if (li.id === 'active2') {
                    const active1El = document.getElementById('active1');
                    className = active1El ? active1El.textContent.trim() : '';
                    subjectName = clickedSubject;

                    renderSubjectMatrix(className, subjectName);

                    if (modalTitle) {
                        modalTitle.textContent = className + ' / ' + subjectName;
                    }
                    if (modalSubBadge) {
                        modalSubBadge.hidden = false;
                    }
                    if (modal) {
                        modal.classList.add('modal-wide');
                        if (!modal.open) {
                            modal.showModal();
                        }
                    }
                    return;
                }

                // 1回目のクリック → 通常の課題一覧表示
                subListItems.forEach((item) => {
                    item.removeAttribute('id');
                });
                li.id = 'active2';
                taskListSet(clickedSubject);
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
                        modalTitle.textContent = className + ' / ' + subjectName + ' / ' + taskName;
                    }
                    if (modalSubBadge) {
                        modalSubBadge.hidden = true;
                    }
                    if (modal) {
                        modal.classList.remove('modal-wide');
                        if (!modal.open) {
                            modal.showModal();
                        }
                    }
                }
            };
        });

        taskList.scrollTop = 0;
    }

    // Mapから該当の result を取得
    function lookupResult(classId, kamoku, kadaiName, userId) {
        const key = classId + '||' + kamoku + '||' + kadaiName + '||' + userId;
        return key in resultMap ? resultMap[key] : undefined;
    }

    // result の値（true / false / null / undefined）に応じた表示テキストとCSSクラスを返す
    function getStatusInfo(resultVal) {
        if (resultVal === true) {
            return { text: "○", className: "status-pass" };
        } else if (resultVal === false) {
            return { text: "×", className: "status-fail" };
        } else if (resultVal === null) {
            return { text: "判定待ち", className: "status-pending" };
        }
        return { text: "未提出", className: "status-unsubmitted" };
    }

    // 活性状態の科目クリック時：行＝課題名、列＝生徒名のマトリクス表を描画
    function renderSubjectMatrix(targetClass, targetSubject) {
        const gridContainer = document.getElementById('student-grid');
        if (!gridContainer) return;

        gridContainer.className = 'matrix-wrapper';
        gridContainer.innerHTML = '';

        const subjectTasks = (tasksValueValue[targetSubject] || []).filter(
            t => t.kadai_name && t.kadai_name.trim() !== '未設定'
        );

        if (subjectTasks.length === 0) {
            const p = document.createElement('p');
            p.className = 'empty-message';
            p.textContent = 'この科目に登録されている課題はありません。';
            gridContainer.appendChild(p);
            return;
        }

        if (membersValueValue.length === 0) {
            const p = document.createElement('p');
            p.className = 'empty-message';
            p.textContent = 'このクラスに登録されている生徒がいません。';
            gridContainer.appendChild(p);
            return;
        }

        const table = document.createElement('table');
        table.className = 'matrix-table';

        // ヘッダー行（列：生徒名）
        const thead = document.createElement('thead');
        const headerRow = document.createElement('tr');

        const cornerTh = document.createElement('th');
        cornerTh.className = 'matrix-corner';
        cornerTh.textContent = '課題名 \\ 生徒名';
        headerRow.appendChild(cornerTh);

        membersValueValue.forEach((member, idx) => {
            const th = document.createElement('th');
            th.className = 'matrix-student-th';
            const numFormatted = String(idx + 1).padStart(2, '0');

            const numSpan = document.createElement('span');
            numSpan.className = 'matrix-stu-num';
            numSpan.textContent = numFormatted;

            const nameSpan = document.createElement('span');
            nameSpan.className = 'matrix-stu-name';
            nameSpan.textContent = member.user_name;
            th.appendChild(numSpan);
            th.appendChild(nameSpan);
            headerRow.appendChild(th);
        });
        thead.appendChild(headerRow);
        table.appendChild(thead);
        // ボディ行（行：課題名、セル：提出結果）
        const tbody = document.createElement('tbody');
        subjectTasks.forEach(taskItem => {
            const tr = document.createElement('tr');
            const taskTh = document.createElement('th');
            taskTh.className = 'matrix-task-th';
            taskTh.textContent = taskItem.kadai_name;
            taskTh.title = taskItem.kadai_name;
            tr.appendChild(taskTh);
            membersValueValue.forEach((member, idx) => {
                const td = document.createElement('td');
                const numFormatted = String(idx + 1).padStart(2, '0');
                const resultVal = lookupResult(
                    targetClass,
                    targetSubject,
                    taskItem.kadai_name,
                    member.user_id
                );
                const status = getStatusInfo(resultVal);
                td.className = 'matrix-cell ' + status.className;
                td.textContent = status.text;
                // セルクリックで該当生徒・課題の採点画面へ遷移
                td.onclick = () => {
                    const currentNendoEl = document.getElementById('current-nendo');
                    const yearText = currentNendoEl ? currentNendoEl.textContent.trim() : '';
                    const formattedTaskNo = targetSubject + '_' + taskItem.kadai_name;
                    sessionStorage.setItem('active3Data', targetClass);
                    sessionStorage.setItem('studentNumberData', numFormatted);
                    sessionStorage.setItem('active2Data', formattedTaskNo);
                    sessionStorage.setItem('active4Data', yearText);
                    location.href = '/teacherResult';
                };
                tr.appendChild(td);
            });
            tbody.appendChild(tr);
        });
        table.appendChild(tbody);
        gridContainer.appendChild(table);
    }
    // 既存の個別課題用グリッド描画
    function renderStudentGrid(studentCount, columnsPerRow = 10) {
        const gridContainer = document.getElementById('student-grid');
            if (!gridContainer) return;
                gridContainer.className = 'student-grid';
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
                    const resultman = lookupResult(
                        className,
                        subjectName,
                        taskName,
                        userId
                    );
                    const status = getStatusInfo(resultman);
                    cell.classList.add(status.className);
                    const numSpan = document.createElement('span');
                    numSpan.className = 'student-number';
                    numSpan.textContent = studentNumber + '_' + name;
                    const contentDiv = document.createElement('div');
                    contentDiv.className = 'cell-content';
                    contentDiv.textContent = status.text;
                    const userIdP = document.createElement('p');
                    userIdP.className = 'userId';
                    userIdP.hidden = true;
                    userIdP.textContent = userId;
                    const stuNumP = document.createElement('p');
                    stuNumP.className = 'studentNumber';
                    stuNumP.hidden = true;
                    stuNumP.textContent = studentNumber;
                    cell.appendChild(numSpan);
                    cell.appendChild(contentDiv);
                    cell.appendChild(userIdP);
                    cell.appendChild(stuNumP);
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
                    const formattedTaskNo = subjectName + '_' + taskName;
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