// データの取り出し
const yearNo = sessionStorage.getItem('active4Data');
const classNo = sessionStorage.getItem('active3Data');
const studentNo = sessionStorage.getItem('studentNumberData');
const taskNo = sessionStorage.getItem('active2Data');

console.log({ yearNo, classNo, studentNo, taskNo });

async function loadStudentSubmission() {
  const payload = JSON.stringify({ yearNo, classNo, studentNo, taskNo });
  const headers = { 'Content-Type': 'application/json' };

  try {
    // 2つのAPIを同時に呼び出して両方完了するまで待つ(逆に到達したらエラー出るから)
    const [orderRes, historyRes] = await Promise.all([
      fetch('/api/search-orders', { method: 'POST', headers, body: payload }),
      fetch('/api/history', { method: 'POST', headers, body: payload })
    ]);

    if (!orderRes.ok) throw new Error(`search-orders HTTPエラー: ${orderRes.status}`);
    if (!historyRes.ok) throw new Error(`history HTTPエラー: ${historyRes.status}`);

    const resData = await orderRes.json();
    const historyList = await historyRes.json();

    console.log('DB検索結果:', resData);
    console.log('履歴検索結果:', historyList);

    const sourcecode = document.getElementById('source_T');
    const codeArea = document.getElementById('teisyutu-code');
    const resultArea = document.getElementById('teisyutu-result');

    if (resData.length > 0) {
      const row = resData[0];

      if (sourcecode) {
        sourcecode.textContent = `年度: ${row.nendo} / 生徒番号: ${row.user_id} / 科目: ${row.kamoku} / 課題番号: ${row.kadai_no}`;
      }
      if (codeArea) {
        codeArea.textContent = row.text ? row.text : '（ソースコードなし／未提出）';
      }
      if (resultArea) {
        resultArea.textContent = row.kekka ? row.kekka : '（実行結果なし）';
      }
    } else {
      if (sourcecode) {
        sourcecode.textContent = '該当するデータがDBに見つかりませんでした';
      }
      if (codeArea) {
        codeArea.textContent = 'データなし';
      }
      if (resultArea) {
        resultArea.textContent = 'データなし';
      }
    }

    // 履歴があるときはミニタブを生成
    if (historyList.length > 0) {
      const codeTabContainer = document.getElementById('version-tabs');
      const resultTabContainer = document.getElementById('result-version-tabs');

      //二重になること防止のために、空にする
      if (codeTabContainer) codeTabContainer.innerHTML = '';
      if (resultTabContainer) resultTabContainer.innerHTML = '';

      // タブの連動
      const selectVersion = (targetIndex) => {
        const selectedItem = historyList[targetIndex];

        if (codeArea) {
          codeArea.textContent = selectedItem.codeContent || '（ソースコードなし）';
        }
        if (resultArea && selectedItem.executionResult != null) {
          resultArea.textContent = selectedItem.executionResult;
        }

        //activeの状態更新
        [codeTabContainer, resultTabContainer].forEach(container => {
          if (!container) return;
          const buttons = container.querySelectorAll('.version-tab-btn');
          buttons.forEach((b, idx) => {
            b.classList.toggle('active', idx === targetIndex);
          });
        });
      };

      [codeTabContainer, resultTabContainer].forEach(container => {
        if (!container) return;
        historyList.forEach((item, index) => {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.textContent = `${item.version}回目`;
          btn.className = 'version-tab-btn';
          btn.onclick = () => selectVersion(index);
          container.appendChild(btn);
        });
      });

      // 最新バージョンの表示
      selectVersion(historyList.length - 1);
    }

  } catch (error) {
    console.error('通信エラー:', error);
  }
}

loadStudentSubmission();
