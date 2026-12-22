const subjectSelect = document.getElementById('subjectSelect');
const subjectMode = document.getElementById('subjectMode');
const taskMode = document.getElementById('taskMode');
const taskSelectionWrap = document.getElementById('taskSelectionWrap');
const deleteTaskBody = document.getElementById('deleteTaskBody');
const deleteSummary = document.getElementById('deleteSummary');
const openDeleteDialog = document.getElementById('openDeleteDialog');
const deleteDialog = document.getElementById('deleteDialog');
const deleteDialogMessage = document.getElementById('deleteDialogMessage');
const trashBody = document.getElementById('trashBody');
const restoreButton = document.getElementById('restoreButton');
const permanentButton = document.getElementById('openPermanentDialog');
const permanentDialog = document.getElementById('permanentDialog');
const permanentDialogMessage = document.getElementById('permanentDialogMessage');
const message = document.getElementById('trashMessage');

let mode = 'subject';
let subjects = [];
let currentTasks = [];

async function api(url, options = {}) {
    const response = await fetch(url, {
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    const data = await response.json();
    if (!response.ok || data.success === false) {
        throw new Error(data.message || '処理に失敗しました。');
    }
    return data;
}

async function loadSubjects() {
    try {
        const data = await api('/api/tasks/subjects');
        subjects = data.subjects;
        subjectSelect.innerHTML = '<option value="">科目を選択してください</option>';
        subjects.forEach((item, index) => {
            const option = document.createElement('option');
            option.value = String(index);
            option.textContent = `${item.class_id} / ${item.kamoku}`;
            subjectSelect.appendChild(option);
        });
    } catch (error) {
        message.textContent = error.message;
    }
}

function selectedSubject() {
    const index = Number(subjectSelect.value);
    return Number.isInteger(index) && subjects[index] ? subjects[index] : null;
}

async function loadTasks() {
    const subject = selectedSubject();
    currentTasks = [];
    deleteTaskBody.innerHTML = '';
    if (!subject) {
        deleteSummary.textContent = '';
        openDeleteDialog.disabled = true;
        return;
    }
    if (mode === 'subject') {
        try {
            const data = await api('/api/tasks/list', {
                method: 'POST',
                body: JSON.stringify({
                    nendo: subject.nendo,
                    classId: subject.class_id,
                    subject: subject.kamoku
                })
            });
            currentTasks = data.tasks;
            deleteSummary.textContent =
                `削除対象: ${subject.kamoku} / 課題数 ${currentTasks.length}件`;
            openDeleteDialog.disabled = currentTasks.length === 0;
        } catch (error) {
            message.textContent = error.message;
        }
        return;
    }
    try {
        const data = await api('/api/tasks/list', {
            method: 'POST',
            body: JSON.stringify({
                nendo: subject.nendo,
                classId: subject.class_id,
                subject: subject.kamoku
            })
        });
        currentTasks = data.tasks;
        deleteTaskBody.innerHTML = currentTasks.map(task => `
            <tr>
                <td><input type="checkbox" class="delete-task-check" value="${task.task_id}"></td>
                <td>${task.kadai_no}</td>
                <td>${escapeHtml(task.kadai_name)}</td>
            </tr>
        `).join('');
        deleteSummary.textContent = `科目: ${subject.kamoku} / 課題数 ${currentTasks.length}件`;
        updateTaskDeleteButton();
    } catch (error) {
        message.textContent = error.message;
    }
}

function escapeHtml(value) {
    const div = document.createElement('div');
    div.textContent = value == null ? '' : String(value);
    return div.innerHTML;
}

function setMode(nextMode) {
    mode = nextMode;
    subjectMode.classList.toggle('active', mode === 'subject');
    taskMode.classList.toggle('active', mode === 'task');
    taskSelectionWrap.hidden = mode !== 'task';
    loadTasks();
}

subjectMode.addEventListener('click', () => setMode('subject'));
taskMode.addEventListener('click', () => setMode('task'));
subjectSelect.addEventListener('change', loadTasks);

deleteTaskBody.addEventListener('change', updateTaskDeleteButton);
function updateTaskDeleteButton() {
    openDeleteDialog.disabled =
        document.querySelectorAll('.delete-task-check:checked').length === 0;
}

openDeleteDialog.addEventListener('click', () => {
    const subject = selectedSubject();
    if (!subject) return;
    if (mode === 'subject') {
        deleteDialogMessage.textContent =
            `${subject.class_id} / ${subject.kamoku} の課題 ${currentTasks.length}件をゴミ箱へ移動します。`;
    } else {
        const names = [...document.querySelectorAll('.delete-task-check:checked')]
            .map(check => currentTasks.find(task => task.task_id === Number(check.value)))
            .filter(Boolean)
            .map(task => task.kadai_name);
        deleteDialogMessage.textContent =
            `選択した課題 ${names.length}件をゴミ箱へ移動します。\n${names.join(' / ')}`;
    }
    deleteDialog.showModal();
});

document.getElementById('deleteCancel').addEventListener('click', () => deleteDialog.close());
document.getElementById('deleteExecute').addEventListener('click', async () => {
    const subject = selectedSubject();
    if (!subject) return;
    document.getElementById('deleteExecute').disabled = true;
    try {
        const taskIds = mode === 'task'
            ? [...document.querySelectorAll('.delete-task-check:checked')]
                .map(check => Number(check.value))
            : [];
        const data = await api('/api/tasks/soft-delete', {
            method: 'POST',
            body: JSON.stringify({
                nendo: subject.nendo,
                classId: subject.class_id,
                subject: subject.kamoku,
                subjectOnly: mode === 'subject',
                taskIds
            })
        });
        message.textContent = data.message;
        deleteDialog.close();
        await loadTasks();
        await loadTrash();
    } catch (error) {
        message.textContent = error.message;
    } finally {
        document.getElementById('deleteExecute').disabled = false;
    }
});

async function loadTrash() {
    try {
        const data = await api('/api/tasks/trash');
        trashBody.innerHTML = data.tasks.map(task => {
            const deletedAt = task.deletedAt == null ? '' :
                new Date(task.deletedAt).toLocaleString('ja-JP');
            const permanentAt = task.permanentDeleteAt == null ? '' :
                new Date(task.permanentDeleteAt).toLocaleString('ja-JP');
            return `
                <tr>
                    <td><input type="checkbox" class="trash-check" value="${task.taskId}"></td>
                    <td>${escapeHtml(task.subject)}</td>
                    <td>${task.taskNumber}</td>
                    <td>${escapeHtml(task.taskName)}</td>
                    <td>${deletedAt}</td>
                    <td>${permanentAt}</td>
                    <td>${escapeHtml(task.answerFiles)}</td>
                </tr>
            `;
        }).join('');
        updateTrashButtons();
    } catch (error) {
        message.textContent = error.message;
    }
}

trashBody.addEventListener('change', updateTrashButtons);
function selectedTrashIds() {
    return [...document.querySelectorAll('.trash-check:checked')]
        .map(check => Number(check.value));
}
function updateTrashButtons() {
    const count = selectedTrashIds().length;
    restoreButton.disabled = count === 0;
    permanentButton.disabled = count === 0;
}

restoreButton.addEventListener('click', async () => {
    try {
        const data = await api('/api/tasks/restore', {
            method: 'POST',
            body: JSON.stringify({ taskIds: selectedTrashIds() })
        });
        message.textContent = data.message;
        await loadTrash();
        await loadTasks();
    } catch (error) {
        message.textContent = error.message;
    }
});

permanentButton.addEventListener('click', () => {
    const ids = selectedTrashIds();
    if (!ids.length) return;
    const rows = [...document.querySelectorAll('.trash-check:checked')]
        .map(check => check.closest('tr').children);
    const names = rows.map(cells => `${cells[1].textContent} / ${cells[3].textContent}`);
    permanentDialogMessage.textContent =
        `選択した課題 ${ids.length}件を完全削除します。\n${names.join('\n')}`;
    permanentDialog.showModal();
});

document.getElementById('permanentCancel').addEventListener('click',
    () => permanentDialog.close());
document.getElementById('permanentExecute').addEventListener('click', async () => {
    document.getElementById('permanentExecute').disabled = true;
    try {
        const data = await api('/api/tasks/permanent-delete', {
            method: 'POST',
            body: JSON.stringify({ taskIds: selectedTrashIds() })
        });
        message.textContent = data.message;
        permanentDialog.close();
        await loadTrash();
    } catch (error) {
        message.textContent = error.message;
    } finally {
        document.getElementById('permanentExecute').disabled = false;
    }
});

loadSubjects();
loadTrash();
