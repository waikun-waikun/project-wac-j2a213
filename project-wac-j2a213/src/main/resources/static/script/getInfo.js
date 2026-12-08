
/*保存したデータを取り出す*/
    const data = sessionStorage.getItem('studentData');
    document.getElementById('result').textContent = `受け取ったデータ：${data}`;

    const active3 = sessionStorage.getItem('active3Data');
    const studentNumber = sessionStorage.getItem('studentNumberData');
    const active2 = sessionStorage.getItem('active2Data');
    console.log(active3);
    console.log(studentNumber);
    console.log(active2);


const yearNo = sessionStorage.getItem('active3Data');
const studentNo = sessionStorage.getItem('studentNumberData');
const taskNo = sessionStorage.getItem('active2Data');

fetch('http://localhost:8080/api/search-orders', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ yearNo, studentNo, taskNo })
})
.then(response => response.json())
.then(data => {
    const sourcecode = document.getElementById('source_T');
    sourcecode.textContent = `年度: ${data.yearNo} / 生徒番号: ${data.studentNo} / 課題番号: ${data.taskNo}`;
});