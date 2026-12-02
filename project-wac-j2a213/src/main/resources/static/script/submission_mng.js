const listItems = document.querySelectorAll('.subject-list li');

listItems.forEach((li, index) => {
    li.onclick = () => {
        listChanger(index + 1);
    };
});

const rightList = document.getElementById('task-list');

const rightData = {
1: ['りんご', 'ばなな', 'みかん', 'ぶどう', 'いちご', 'メロン', 'パイナップル'],
2: ['キャベツ', 'にんじん', 'トマト', 'きゅうり', '玉ねぎ'],
3: ['お茶', 'コーヒー', 'オレンジジュース', '水']
};

function listChanger(index) {

    rightList.innerHTML = '';

    const items = rightData[index];

    // 3. 新しい項目を右のリストに追加
    items.forEach(text => {
    const li = document.createElement('li');
    li.textContent = text;
    rightList.appendChild(li);
    });

    // 4. 右のリストのスクロール位置を一番上に戻す
    rightList.scrollTop = 0;

}