const subListItems = document.querySelectorAll('.subject-list li');

const classList = document.getElementById('class-list');

subListItems.forEach((li, index) => {
    li.onclick = () => {
        listSet(index + 1);
        subListItems.forEach((item) => {
            item.removeAttribute('id');
        });
        li.id = 'active1';
        classList.classList.replace('class-list', 'hidden');
    };
});

const taskList = document.getElementById('task-list');

document.addEventListener('DOMContentLoaded', () => {
    listSet(1);
    subListItems[0].id = 'active1';
});

const modal = document.getElementById('Modal');
const modalTitle = document.getElementById('modalTitle');
const closeModalBtn = document.getElementById('closeModalBtn');

function listSet(index) {

    if(index > Object.keys(taskData).length) {
        index = 4;
    }

    taskList.innerHTML = '';

    const items = taskData[index];

    items.forEach(text => {
        const li = document.createElement('li');
        li.textContent = text;
        taskList.appendChild(li);
    });

    const taskListItems = document.querySelectorAll('.task-list li');

    taskListItems.forEach((li) => {
        li.onclick = () => {
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                taskListItems.forEach((item) => {
                    item.removeAttribute('id');
                });
                li.id = 'active2';
                classList.classList.replace('hidden', 'class-list');
            }
        };
    });

    const classListItems = document.querySelectorAll('#class-list li');

    classListItems.forEach((li) => {
        li.onclick = () => {
            if(document.querySelector('.class-list')) {
                const TitleText = li.textContent + '　' + document.getElementById('active2').textContent;
                modalTitle.textContent = TitleText;
                li.id = 'active3';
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

const studentCellItems = document.querySelectorAll('.student-cell');

studentCellItems.forEach((cell) => {
    cell.onclick = () => {
        const studentData = document.getElementById('active3').textContent + cell.querySelector('.student-number').textContent + ' / ' + document.getElementById('active2').textContent;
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

const taskData = {
1: ['Java_task1', 
    'Java_task2', 
    'Java_task3', 
    'Java_task4', 
    'Java_task5', 
    'Java_task6', 
    'Java_task7', 
    'Java_task8', 
    'Java_task9', 
    'Java_task10',],

2: ['Python_task1', 
    'Python_task2', 
    'Python_task3', 
    'Python_task4', 
    'Python_task5', 
    'Python_task6', 
    'Python_task7', 
    'Python_task8', 
    'Python_task9', 
    'Python_task10'],

3: ['DataBase_task1', 
    'DataBase_task2', 
    'DataBase_task3', 
    'DataBase_task4', 
    'DataBase_task5', 
    'DataBase_task6', 
    'DataBase_task7', 
    'DataBase_task8', 
    'DataBase_task9', 
    'DataBase_task10'],

4: ['未設定']
};