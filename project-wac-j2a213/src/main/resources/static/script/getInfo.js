const yearNo = sessionStorage.getItem('active4Data');
const classNo = sessionStorage.getItem('active3Data');
const studentNo = sessionStorage.getItem('studentNumberData');
const taskNo = sessionStorage.getItem('active2Data');

console.log({ yearNo, classNo, studentNo, taskNo });

async function loadStudentSubmission() {

  if (!yearNo || !classNo || !studentNo || !taskNo) {
    console.warn('必要なセッション情報が不足しています');
    const sourcecode = document.getElementById('source_T');
    if (sourcecode) {
      sourcecode.textContent = '表示に必要な情報（年度・クラス・生徒番号・課題番号）が不足しています。';
    }
    return;
  }
  const payload = JSON.stringify({ yearNo, classNo, studentNo, taskNo });
  const headers = { 'Content-Type': 'application/json' };

  try {
    // 通信が両方完了するまで待機する
    const [orderRes, historyRes] = await Promise.all([
      fetch('/api/search-orders', { method: 'POST', headers, body: payload }),
      fetch('/api/history', { method: 'POST', headers, body: payload })
    ]);

    if (!orderRes.ok) throw new Error(`search-orders HTTPエラー: ${orderRes.status}`);
    if (!historyRes.ok) throw new Error(`history HTTPエラー: ${historyRes.status}`);

    const rawResData = await orderRes.json();
    const rawHistoryList = await historyRes.json();

    const resData = Array.isArray(rawResData) ? rawResData : [];
    const historyList = Array.isArray(rawHistoryList) ? rawHistoryList : [];

    console.log('DB検索結果:', resData);
    console.log('履歴検索結果:', historyList);

    const sourcecode = document.getElementById('source_T');
    const codeArea = document.getElementById('teisyutu-code');
    const modelCodeArea = document.getElementById('model-code'); 
    const resultArea = document.getElementById('teisyutu-result');
    const modelResultArea = document.getElementById('model-result');

    const codeTabContainer = document.getElementById('version-tabs');
    const resultTabContainer = document.getElementById('result-version-tabs');

    // 履歴の番号
    let currentVersionIndex = historyList.length > 0 ? historyList.length - 1 : 0;
    // 最新の提出を最初に表示する
    let currentCaseIndex = 0;

    // resData にデータがあれば先頭を取り出す / なければnullを入れる
    const taskInfo = resData.length > 0 ? resData[0] : null;
    // フォールバック
    const testCases = taskInfo && Array.isArray(taskInfo.testCases) ? taskInfo.testCases : [];

    // taskInfo.model_code に中身があればそのまま表示し、データが存在しない場合は終了する
    if (taskInfo) {
      if (sourcecode) {
        sourcecode.textContent = `年度: ${taskInfo.nendo} / 生徒番号: ${taskInfo.user_id} / 科目: ${taskInfo.kamoku} / 課題番号: ${taskInfo.kadai_no}`;
      }
      if (modelCodeArea) {
        modelCodeArea.textContent = taskInfo.model_code ?? '（模範ソースコードなし）';
      }
    } else {
      if (sourcecode) sourcecode.textContent = '該当するデータがDBに見つかりませんでした';
      if (codeArea) codeArea.textContent = 'データなし';
      if (modelCodeArea) modelCodeArea.textContent = 'データなし'; 
      if (resultArea) resultArea.textContent = 'データなし';
      if (modelResultArea) modelResultArea.textContent = 'データなし';
      if (codeTabContainer) codeTabContainer.innerHTML = '';
      if (resultTabContainer) resultTabContainer.innerHTML = '';
      return;
    }

    const updateDisplay = () => {
      const selectedHistory = historyList[currentVersionIndex] || null;
      const selectedTestCase = testCases[currentCaseIndex] || null;

      if (codeArea) {
        if (selectedHistory) {
          codeArea.textContent = selectedHistory.codeContent ?? '（ソースコードなし）';
        } else {
          codeArea.textContent = taskInfo.text ?? '（ソースコードなし／未提出）';
        }
      }

      //選択中のテストケースに対応する出力結果（caseRes.output）を取り出して表示する
      if (resultArea) {
        if (selectedHistory && Array.isArray(selectedHistory.caseResults)) {
          const caseRes = selectedHistory.caseResults[currentCaseIndex];
          resultArea.textContent = caseRes && caseRes.output != null
            ? caseRes.output
            : '（このケースの実行結果なし）';
      // 結果はないが、履歴データに executionResult があればそれを出す
        } else if (selectedHistory && selectedHistory.executionResult != null) {
          resultArea.textContent = selectedHistory.executionResult;
      // DBのメイン情報にある結果（taskInfo.kekka）を表示
        } else {
          resultArea.textContent = taskInfo.kekka ?? '（実行結果なし）';
        }
      }

      if (modelResultArea) {
        if (selectedTestCase && selectedTestCase.expected_output != null) {
          modelResultArea.textContent = selectedTestCase.expected_output;
        } else {
          modelResultArea.textContent = taskInfo.model_kekka ?? '（模範出力結果なし）';
        }
      }

      if (codeTabContainer) {
        const buttons = codeTabContainer.querySelectorAll('.version-tab-btn');
        buttons.forEach((btn, idx) => {
          btn.classList.toggle('active', idx === currentVersionIndex);
        });
      }

      if (resultTabContainer) {
        const buttons = resultTabContainer.querySelectorAll('.version-tab-btn');
        buttons.forEach((btn, idx) => {
          btn.classList.toggle('active', idx === currentCaseIndex);
        });
      }
    };

    if (codeTabContainer) {
      // 古いタブをリセットする
      codeTabContainer.innerHTML = '';
      if (historyList.length > 0) {
        historyList.forEach((item, index) => {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.textContent = `${item.version}回目`;
          btn.className = 'version-tab-btn';
          btn.onclick = () => {
            currentVersionIndex = index;
            updateDisplay();
          };
          codeTabContainer.appendChild(btn);
        });
      }
    }

    if (resultTabContainer) {
      resultTabContainer.innerHTML = '';

      if (testCases.length > 0) {
        testCases.forEach((tc, index) => {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.textContent = `ケース${index + 1}`;
          btn.className = 'version-tab-btn';
          btn.onclick = () => {
            currentCaseIndex = index;
            updateDisplay();
          };
          resultTabContainer.appendChild(btn);
        });
      }
    }

    updateDisplay();

  } catch (error) {
    console.error('通信エラー:', error);
  }
}

loadStudentSubmission();
