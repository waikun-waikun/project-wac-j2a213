const subjectSelect = document.getElementById('editSubject');
const taskBody = document.getElementById('editTaskBody');
const message = document.getElementById('editMessage');
let subjects = [];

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
    try {
        const data = await api('/api/tasks/subjects');
        subjects = data.subjects;
        subjectSelect.innerHTML = '<option value="">科目を選択してください</option>';
        subjects.forEach((subject, index) => {
            const option = document.createElement('option');
            option.value = String(index);
            option.textContent = `${subject.class_id} / ${subject.kamoku}`;
            subjectSelect.appendChild(option);
        });
    } catch (error) {
        message.textContent = error.message;
    }
}

subjectSelect.addEventListener('change', async () => {
    const subject = subjects[Number(subjectSelect.value)];
    taskBody.innerHTML = '';
    if (!subject) return;
    try {
        const data = await api('/api/tasks/list', {
            method: 'POST',
            body: JSON.stringify({
                nendo: subject.nendo,
                classId: subject.class_id,
                subject: subject.kamoku
            })
        });
        taskBody.innerHTML = data.tasks.map(task => `
            <tr>
                <td>${task.kadai_no}</td>
                <td>${task.kadai_name}</td>
                <td>
                    ${task.answer_file_id
                        ? `<button type="button" data-answer-id="${task.answer_file_id}">編集</button>`
                        : '解答ファイルなし'}
                </td>
            </tr>
        `).join('');
        taskBody.querySelectorAll('[data-answer-id]').forEach(button => {
            button.addEventListener('click', () => {
                window.location.href =
                    `/testcase.html?answerFileId=${encodeURIComponent(button.dataset.answerId)}`;
            });
        });
    } catch (error) {
        message.textContent = error.message;
    }
});

loadSubjects();
