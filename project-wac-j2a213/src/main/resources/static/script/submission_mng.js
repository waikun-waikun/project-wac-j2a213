const subListItems = document.querySelectorAll('.subject-list li');

subListItems.forEach((li, index) => {
    li.onclick = () => {
        listSet(index);
        subListItems.forEach((item) => {
            item.removeAttribute('id');
        });
        li.id = 'active';
    };
});

const taskList = document.getElementById('task-list');

const grouped = tasks.reduce((acc, item) => {
    const key = item.kamoku;
    if (!acc[key]) {
        acc[key] = [];
    }
    acc[key].push(item);
    return acc;
}, {});

const tasksValue = Object.values(grouped);

document.addEventListener('DOMContentLoaded', () => {
    if (subListItems.length >= 1) {
        listSet(0);
        subListItems[0].id = 'active';
    }
});

function listSet(index) {
    taskList.innerHTML = '';

    const items = tasksValue[index] || [];

    items.forEach(item => {
        const li = document.createElement('li');
        li.textContent = item.kadai_name;
        li.dataset.kamoku = item.kamoku;
        li.dataset.time = item.submitted_at;
        li.dataset.result = item.result;

        li.dataset.nendo = item.nendo;
        li.dataset.classId = item.class_id;
        li.dataset.syusseki = item.syusseki;
        li.dataset.kadaiNo = item.kadai_no;

        taskList.appendChild(li);
    });

    const taskListItems = document.querySelectorAll('.task-list li');

    const modal = document.getElementById('Modal');
    const modalTitle = document.getElementById('modalTitle');
    const submitTime = document.getElementById('submitTime');
    const judge = document.getElementById('judge');
    let judgeMark = "";
    const detailBtn = document.getElementById('detailBtn'); 
    const closeModalBtn = document.getElementById('closeModalBtn');

    taskListItems.forEach((li) => {
        li.onclick = () => {
            modalTitle.textContent = li.dataset.kamoku + " " + li.textContent;
            submitTime.textContent = li.dataset.time;
            if(li.dataset.result === "null") {
                judgeMark = "判定待ち";
            } else if(li.dataset.result === "true") {
                judgeMark = "○";
            } else {
                judgeMark = "×";
            }
            judge.textContent = judgeMark;

            sessionStorage.setItem('active4Data', li.dataset.nendo);
            sessionStorage.setItem('active3Data', li.dataset.classId);
            sessionStorage.setItem('studentNumberData', li.dataset.syusseki);
            sessionStorage.setItem('active2Data', `${li.dataset.kamoku}_task${li.dataset.kadaiNo}`);

            modal.showModal();
        };
    });


    if (detailBtn) {
        detailBtn.onclick = () => {
            location.href = '/studentResult';
        };
    }

    closeModalBtn.addEventListener('click', () => {
        modal.close();
    });

    modal.addEventListener('click', (event) => {
        if (event.target === modal) {
            modal.close();
        }
    });

    taskList.scrollTop = 0;
}