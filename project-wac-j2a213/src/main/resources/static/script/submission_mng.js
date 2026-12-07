const subListItems = document.querySelectorAll('.subject-list li');

subListItems.forEach((li, index) => {
    li.onclick = () => {
        listSet(index + 1);
    };
});

const taskList = document.getElementById('task-list');

document.addEventListener('DOMContentLoaded', () => {
    // listSet(1);
});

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

    const modal = document.getElementById('Modal');
    const modalTitle = document.getElementById('modalTitle');
    const closeModalBtn = document.getElementById('closeModalBtn');

    taskListItems.forEach((li) => {
        li.onclick = () => {
            if(li.textContent === '未設定'){
                alert("設定されてないよ");
            } else {
                modalTitle.textContent = li.textContent;
                modal.showModal();
            }
        };
    });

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