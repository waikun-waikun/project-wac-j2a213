const subjectSelect = document.getElementById('orderSubject');
const orderList = document.getElementById('orderList');
const sortNameButton = document.getElementById('sortNameButton');
const saveOrderButton = document.getElementById('saveOrderButton');
const message = document.getElementById('orderMessage');

let subjects = [];
let tasks = [];
let draggedIndex = null;

async function api(url, options) {
    const response = await fetch(url, {
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json' },
        ...options
    });
    const data = await response.json();
    if (!response.ok || data.success === false) throw new Error(data.message || '処理に失敗しました。');
    return data;
}

async function loadSubjects() {
    const data = await api('/api/tasks/subjects');
    subjects = data.subjects;
    subjectSelect.innerHTML = '<option value="">科目を選択してください</option>';
    subjects.forEach((subject, index) => {
        const option = document.createElement('option');
        option.value = String(index);
        option.textContent = `${subject.class_id} / ${subject.kamoku}`;
        subjectSelect.appendChild(option);
    });
}

function selectedSubject() {
    const index = Number(subjectSelect.value);
    return Number.isInteger(index) && subjects[index] ? subjects[index] : null;
}

async function loadTasks() {
    const subject = selectedSubject();
    tasks = [];
    render();
    if (!subject) return;
    const data = await api('/api/tasks/list', {
        method: 'POST',
        body: JSON.stringify({
            nendo: subject.nendo,
            classId: subject.class_id,
            subject: subject.kamoku
        })
    });
    tasks = data.tasks;
    render();
}

function escapeHtml(value) {
    const div = document.createElement('div');
    div.textContent = value == null ? '' : String(value);
    return div.innerHTML;
}

function moveTask(fromIndex, toIndex) {
    if (fromIndex < 0 || toIndex < 0 || fromIndex >= tasks.length || toIndex >= tasks.length) return;
    const [task] = tasks.splice(fromIndex, 1);
    tasks.splice(toIndex, 0, task);
    render();
}

function render() {
    orderList.innerHTML = '';
    tasks.forEach((task, index) => {
        const li = document.createElement('li');
        li.className = 'order-item';
        li.draggable = true;
        li.dataset.index = String(index);
        li.innerHTML = `
            <span class="order-number">${index + 1}</span>
            <span>${escapeHtml(task.kadai_name)}</span>
            <span class="order-buttons">
                <button type="button" data-action="up" aria-label="上へ">▲</button>
                <button type="button" data-action="down" aria-label="下へ">▼</button>
            </span>
        `;
        li.addEventListener('dragstart', () => {
            draggedIndex = index;
            li.classList.add('dragging');
        });
        li.addEventListener('dragend', () => li.classList.remove('dragging'));
        li.addEventListener('dragover', event => event.preventDefault());
        li.addEventListener('drop', event => {
            event.preventDefault();
            if (draggedIndex !== null) moveTask(draggedIndex, index);
            draggedIndex = null;
        });
        li.querySelector('[data-action="up"]').addEventListener('click', () => moveTask(index, index - 1));
        li.querySelector('[data-action="down"]').addEventListener('click', () => moveTask(index, index + 1));
        orderList.appendChild(li);
    });
    const enabled = tasks.length > 0;
    sortNameButton.disabled = !enabled;
    saveOrderButton.disabled = !enabled;
}

subjectSelect.addEventListener('change', loadTasks);
sortNameButton.addEventListener('click', () => {
    tasks.sort((left, right) =>
        String(left.kadai_name).localeCompare(String(right.kadai_name), 'ja'));
    render();
});
saveOrderButton.addEventListener('click', async () => {
    const subject = selectedSubject();
    if (!subject) return;
    saveOrderButton.disabled = true;
    try {
        const data = await api('/api/tasks/order', {
            method: 'POST',
            body: JSON.stringify({
                nendo: subject.nendo,
                classId: subject.class_id,
                subject: subject.kamoku,
                taskIds: tasks.map(task => task.task_id)
            })
        });
        message.textContent = data.message;
        await loadTasks();
    } catch (error) {
        message.textContent = error.message;
    } finally {
        saveOrderButton.disabled = false;
    }
});

loadSubjects();
