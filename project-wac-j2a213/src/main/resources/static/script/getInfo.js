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