const classList = document.getElementById('class-list');
const subjectList = document.getElementById('subject-list');
const taskList = document.getElementById('task-list');

const classListItems = document.querySelectorAll('.class-list li');

const modal = document.getElementById('Modal');
const modalTitle = document.getElementById('modalTitle');
const closeModalBtn = document.getElementById('closeModalBtn');

let tasksValueValue;

document.addEventListener('DOMContentLoaded', () => {
    subListSet(0);
    classListItems[0].id = 'active1';
});

const subGrouped = subs.reduce((acc, item) => {
    const key = item.class_id;
    if (!acc[key]) {
        acc[key] = [];
    }
    acc[key].push(item);
    return acc;
}, {});

const subsValue = Object.values(subGrouped);
// console.log(subsValue);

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

const tasksValue = Object.values(taskGrouped);
console.log(tasksValue);

classListItems.forEach((li, index) => {
    li.onclick = () => {
        subListSet(index);

        tasksValueValue = tasksValue[index];
        console.log(tasksValueValue);

        classListItems.forEach((item) => {
            item.removeAttribute('id');
        });
        li.id = 'active1';
    };
});

function subListSet(index) {
    subjectList.innerHTML = '';
    taskList.innerHTML = '';

    const subitems = subsValue[index];

    subitems.forEach(item => {
        const li = document.createElement('li');
        li.textContent = item.kamoku;
        subjectList.appendChild(li);
    });

    const subListItems = document.querySelectorAll('.subject-list li');

    subListItems.forEach((li, index) => {
        li.onclick = () => {
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                taskListSet(index);
                subListItems.forEach((item) => {
                    item.removeAttribute('id');
                });
                li.id = 'active2';
            }
        };
    });

    /*
    const taskListItems = document.querySelectorAll('#task-list li');

    taskListItems.forEach((li) => {
        li.onclick = () => {
            if(document.querySelector('.task-list')) {
                li.id = 'active3';
                const TitleText = document.getElementById('active1').textContent + " " + document.getElementById('active2').textContent + " " + document.getElementById('active3').textContent;
                modalTitle.textContent = TitleText;
                modal.showModal();
            }
        };
    });

    closeModalBtn.addEventListener('click', () => {
        document.getElementById('active3').removeAttribute('id');
        modal.close();
    });

    modal.addEventListener('click', (event) => {
        if (event.target === modal) {
            document.getElementById('active3').removeAttribute('id');
            modal.close();
        }
    });

    
    taskList.scrollTop = 0;
    */
}

function taskListSet(index) {
    taskList.innerHTML = '';

    console.log(tasksValueValue);

    /*
    const taskitems = tasksValue[classIdx][index];

    taskitems.forEach(item => {
        const li = document.createElement('li');
        li.textContent = item.kadai_name;
        taskList.appendChild(li);
    });

    const taskListItems = document.querySelectorAll('.task-list li');

    taskListItems.forEach((li) => {
        li.onclick = () => {
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                li.id = 'active3';
                const TitleText = document.getElementById('active1').textContent + " " + document.getElementById('active2').textContent + " " + document.getElementById('active3').textContent;
                modalTitle.textContent = TitleText;
                modal.showModal();
            }
        };
    });

    closeModalBtn.addEventListener('click', () => {
        document.getElementById('active3').removeAttribute('id');
        modal.close();
    });

    modal.addEventListener('click', (event) => {
        if (event.target === modal) {
            document.getElementById('active3').removeAttribute('id');
            modal.close();
        }
    });

    
    taskList.scrollTop = 0;
    */
}

const studentCellItems = document.querySelectorAll('.student-cell');

studentCellItems.forEach((cell) => {
    cell.onclick = () => {
        const studentData = document.getElementById('active1').textContent + cell.querySelector('.student-number').textContent + ' / ' + document.getElementById('active2').textContent + ' ' + document.getElementById('active3').textContent;
        alert('課題結果画面[ ' + studentData + ' ]に遷移');
    
        const active3Text = "2026" //document.getElementById('active4').textContent;
        const studentNumber = cell.querySelector('.student-number').textContent;
        const active2Text = document.getElementById('active2').textContent;
        const active4Text = document.getElementById('active3').textContent;

        sessionStorage .setItem('studentData', studentData);
        sessionStorage.setItem('active3Data', active4Text);
        sessionStorage.setItem('studentNumberData', studentNumber);
        sessionStorage.setItem('active2Data', active2Text);
        sessionStorage.setItem('active4Data', active3Text);

        location.href = 'teacherResult.html';
    };
});






/*------------------------以下テストデータ------------------------*/

const subjectData = {
1: ['Java', 
    'Python', 
    'SQL'],

2: ['Python', 
    'SQL'],

3: ['Java', 
    'SQL'],

4: ['未設定']
};

const taskData = {
1: ['Practice1',
    'Practice2',
    'Practice3',
    'Practice4',
    'Practice5',
    'Practice6',
    'Practice7',
    'Practice8',
    'Practice9',
    'Practice10'],

2: ['Practice1',
    'Practice2',
    'Practice3',
    'Practice4',
    'Practice5',
    'Practice6',
    'Practice7',
    'Practice8'],

3: ['Practice1',
    'Practice2',
    'Practice3',
    'Practice4',
    'Practice5'],

4: ['未設定']
};