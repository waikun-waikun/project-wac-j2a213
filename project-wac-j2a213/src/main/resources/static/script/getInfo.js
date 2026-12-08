
/*保存したデータを取り出す*/
const data = sessionStorage.getItem('studentData');
document.getElementById('result').textContent = `受け取ったデータ：${data}`;

const active3 = sessionStorage.getItem('active3Data');
const studentNumber = sessionStorage.getItem('studentNumberData');
const active2 = sessionStorage.getItem('active2Data');
const active4 = sessionStorage.getItem('active4Data');
   

const yearNo = sessionStorage.getItem('active4Data');
const classNo = sessionStorage.getItem('active3Data');
const studentNo = sessionStorage.getItem('studentNumberData');
const taskNo = sessionStorage.getItem('active2Data'); 
console.log({ yearNo, classNo, studentNo, taskNo });

const formattedClass = classNo ? classNo.replace(/^J/, 'j') : '';

let kamoku = '';
let kadaiNo = '';
if (taskNo && taskNo.includes('_task')) {
  [kamoku, kadaiNo] = taskNo.split('_task');
}

fetch('http://localhost:8080/api/search-orders', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ yearNo, classNo, studentNo, taskNo })
})
.then(response => {
  if (!response.ok) {
    throw new Error(`HTTPエラー: ${response.status}`);
  }
  return response.json();
})
.then(resData => {
  console.log('DB検索結果:', resData);
  const sourcecode = document.getElementById('source_T');

  if (resData.length > 0) {
    const row = resData[0];
    sourcecode.textContent = `年度: ${row.nendo} / 生徒番号: ${row.user_id} / 科目: ${row.kamoku} / 課題番号: ${row.kadai_no}`;
  } else {
    sourcecode.textContent = '該当するデータがDBに見つかりませんでした';
  }
})
.catch(error => {
  console.error('通信エラー:', error);
});