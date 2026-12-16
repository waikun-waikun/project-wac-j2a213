const classList = document.getElementById('class-list');
const subjectList = document.getElementById('subject-list');
const taskList = document.getElementById('task-list');

const classListItems = document.querySelectorAll('.class-list li');

const modal = document.getElementById('Modal');
const modalTitle = document.getElementById('modalTitle');
const closeModalBtn = document.getElementById('closeModalBtn');

let tasksValueValue = {};
let membersValueValue = [];
let className;
let subjectName;
let taskName;
let studentNumber;

// console.log(results);

document.addEventListener('DOMContentLoaded', () => {
    if(classListItems.length >= 1) {
        classListItems[0].id = 'active1';
        selectClass(classListItems[0]);
    }
});

const subGrouped = subs.reduce((acc, item) => {
    const key = item.class_id;
    if (!acc[key]) {
        acc[key] = [];
    }
    acc[key].push(item);
    return acc;
}, {});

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

const memberGrouped = members.reduce((acc, item) => {
    const key = item.class_id;
    if (!acc[key]) {
        acc[key] = [];
    }
    acc[key].push(item);
    return acc;
}, {});

classListItems.forEach((li) => {
    li.onclick = () => {
        selectClass(li);
    };
});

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
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                taskListSet(li.textContent);

                subListItems.forEach((item) => {
                    item.removeAttribute('id');
                });
                li.id = 'active2';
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
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                li.id = 'active3';

                className = document.getElementById('active1').textContent.trim();
                subjectName = document.getElementById('active2').textContent;
                taskName = document.getElementById('active3').textContent;

                renderStudentGrid(membersValueValue.length, 10);
                cellEventSet();

                const TitleText = 
                document.getElementById('active1').textContent + " " + 
                document.getElementById('active2').textContent + " " + 
                document.getElementById('active3').textContent;

                modalTitle.textContent = TitleText;

                modal.showModal();
            }
        };
    });

    closeModalBtn.addEventListener('click', () => {
        if(document.getElementById('active3')) {
            document.getElementById('active3').removeAttribute('id');
        }
        modal.close();
    });

    modal.addEventListener('click', (event) => {
        if (event.target === modal) {
            if(document.getElementById('active3')) {
                document.getElementById('active3').removeAttribute('id');
            }
            modal.close();
        }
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
            const resultman = 
            getResult(
                results,
                className,
                subjectName,
                taskName,
                userId
            );
            let content = "未提出";
            if(resultman === null) {
                content = "判定待ち";
            } else if(resultman === true) {
                content = "○";
            } else if(resultman === false){
                content = "×";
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
            if(cell.querySelector('.studentNumber')) {
                // const studentNumber = cell.querySelector('.student-number').textContent;
                // const useruserIdId = cell.querySelector('.userId').textContent;
                const yearText = document.getElementById('current-nendo').textContent;
                // alert(className);

                // console.log(studentNumber, useruserIdId);

                // console.log(getResult(
                //     results,
                //     'J2A1',
                //     subjectName,
                //     taskName,
                //     useruserIdId
                // ))

                // const studentData = className + studentNumber + ' / ' + subjectName + ' ' + taskName;
                // alert('課題結果画面[ ' + studentData + ' ]に遷移');

                // const taskNum = taskName.replace(/[^0-9]/g, ''); 
                const formattedTaskNo = subjectName + '_' + taskName;

                // sessionStorage.setItem('studentData', studentData);
                sessionStorage.setItem('active3Data', className);       // classNo に入る（J1A1）
                sessionStorage.setItem('studentNumberData', cell.querySelector('.studentNumber').textContent); // studentNo に入る（01）
                sessionStorage.setItem('active2Data', formattedTaskNo); // taskNo に入る（Python_task1）
                sessionStorage.setItem('active4Data', yearText);        // yearNo に入る（2026）

                location.href = '/teacherResult';
            }
        };
    });
}