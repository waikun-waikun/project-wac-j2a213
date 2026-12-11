const classList = document.getElementById('class-list');
const subjectList = document.getElementById('subject-list');
const taskList = document.getElementById('task-list');

const classListItems = document.querySelectorAll('.class-list li');

const modal = document.getElementById('Modal');
const modalTitle = document.getElementById('modalTitle');
const closeModalBtn = document.getElementById('closeModalBtn');

let tasksValueValue;
// let subsub;
let subitems;

document.addEventListener('DOMContentLoaded', () => {
    subListSet(0);
    tasksValueValue = tasksValue[0];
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
// console.log(tasksValue);

classListItems.forEach((li, index) => {
    li.onclick = () => {
        subListSet(index);

        tasksValueValue = tasksValue[index];

        renderStudentGrid(30, 10);

        classListItems.forEach((item) => {
            item.removeAttribute('id');
        });
        li.id = 'active1';
    };
});

function subListSet(index) {

    subjectList.innerHTML = '';
    taskList.innerHTML = '';

    subitems = subsValue[index];

    // console.log(subitems);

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

                // subsub = subitems[index].kamoku

                // console.log(subsub);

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

    // console.log(subsub);

    // console.log(subitems[index].kamoku);

    // subsub = subitems[index].kamoku;

    const taskitems = (tasksValueValue[subitems[index].kamoku]);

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
}

/**
 * 生徒管理表のグリッドを生成する関数
 * @param {number} studentCount - 生徒の人数
 * @param {number} columnsPerRow - 1行あたりの列数（例：10列なら10の倍数で空セルを埋める）
 */
function renderStudentGrid(studentCount, columnsPerRow = 10) {
    const gridContainer = document.getElementById('student-grid');
    gridContainer.innerHTML = ''; // 既存の中身をリセット

    // 行を綺麗に揃えるための総マス数を計算（例：30人・10列なら40マスにする場合は + columnsPerRow を調整）
    // ちょうど次の倍数まで埋める場合は Math.ceil(studentCount / columnsPerRow) * columnsPerRow
    const totalCells = Math.ceil((studentCount + 1) / columnsPerRow) * columnsPerRow;

    const fragment = document.createDocumentFragment();

    for (let i = 1; i <= totalCells; i++) {
        const cell = document.createElement('div');

        if (i <= studentCount) {
            // 生徒がいるマス
            cell.className = 'student-cell';
            const numFormatted = String(i).padStart(2, '0'); // 01, 02... の2桁ゼロ埋め
            cell.innerHTML = `<span class="student-number">${numFormatted}</span><div class="cell-content">ー</div>`;
        } else {
        // 余白の空マス
            cell.className = 'student-cell empty-cell';
        }

        fragment.appendChild(cell);
    }

    gridContainer.appendChild(fragment);
}

// 実行例：生徒30人、1行10列で生成（結果：生徒30マス + 空10マス = 40マス

/*
const studentCellItems = document.querySelectorAll('.student-cell');

studentCellItems.forEach((cell) => {
    cell.onclick = () => {
        const className = document.getElementById('active1').textContent;   // 例: J1A1
        const subjectName = document.getElementById('active2').textContent; // 例: Python
        const taskName = document.getElementById('active3').textContent;    // 例: Practice1
        const studentNumber = cell.querySelector('.student-number').textContent; // 例: 01
        const yearText = "2026";

        const studentData = className + studentNumber + ' / ' + subjectName + ' ' + taskName;
        alert('課題結果画面[ ' + studentData + ' ]に遷移');

        // "Practice1" から数字の "1" だけを取り出し、"Python_task1" の形式に組み立てる
        const taskNum = taskName.replace(/[^0-9]/g, ''); 
        const formattedTaskNo = subjectName + '_task' + taskNum;

        sessionStorage.setItem('studentData', studentData);
        sessionStorage.setItem('active3Data', className);       // classNo に入る（J1A1）
        sessionStorage.setItem('studentNumberData', studentNumber); // studentNo に入る（01）
        sessionStorage.setItem('active2Data', formattedTaskNo); // taskNo に入る（Python_task1）
        sessionStorage.setItem('active4Data', yearText);        // yearNo に入る（2026）

        location.href = '/teacherResult';
    };
});
*/