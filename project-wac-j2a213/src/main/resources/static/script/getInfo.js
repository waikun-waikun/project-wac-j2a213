const yearNo = sessionStorage.getItem('active4Data');
const classNo = sessionStorage.getItem('active3Data');
const studentNo = sessionStorage.getItem('studentNumberData');
const taskNo = sessionStorage.getItem('active2Data');

console.log({ yearNo, classNo, studentNo, taskNo });

// エラー時に画面全体をリセットしてメッセージを表示する共通関数
function showErrorState(titleMessage, detailMessage = '表示できません') {
  const sourcecode = document.getElementById('source_T');
  const codeArea = document.getElementById('teisyutu-code');
  const modelCodeArea = document.getElementById('model-code');
  const resultArea = document.getElementById('teisyutu-result');
  const modelResultArea = document.getElementById('model-result');
  const codeTabContainer = document.getElementById('version-tabs');
  const resultTabContainer = document.getElementById('result-version-tabs');

  if (sourcecode) sourcecode.textContent = titleMessage;
  if (codeArea) codeArea.textContent = detailMessage;
  if (modelCodeArea) modelCodeArea.textContent = detailMessage;
  if (resultArea) resultArea.textContent = detailMessage;
  if (modelResultArea) modelResultArea.textContent = detailMessage;
  if (codeTabContainer) codeTabContainer.innerHTML = '';
  if (resultTabContainer) resultTabContainer.innerHTML = '';
}

async function loadStudentSubmission() {
  if (!yearNo || !classNo || !studentNo || !taskNo) {
    console.warn('必要なセッション情報が不足しています');
    showErrorState('表示に必要な情報（年度・クラス・生徒番号・課題番号）が不足しています。', 'データなし');
    return;
  }

  const payload = JSON.stringify({ yearNo, classNo, studentNo, taskNo });
  const headers = { 'Content-Type': 'application/json' };

  try {
    // 通信が両方完了するまで待機する（credentialsを明示してセッションを確実に送る）
    const [orderRes, historyRes] = await Promise.all([
      fetch('/api/search-orders', { method: 'POST', headers, body: payload, credentials: 'same-origin' }),
      fetch('/api/history', { method: 'POST', headers, body: payload, credentials: 'same-origin' })
    ]);

    // 401（未ログイン）と 403（権限なし）をステータスコードで判定して例外を投げる
    for (const res of [orderRes, historyRes]) {
      if (!res.ok) {
        const err = new Error(`HTTPエラー: ${res.status}`);
        err.status = res.status;
        throw err;
      }
    }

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

    let currentVersionIndex = historyList.length > 0 ? historyList.length - 1 : 0;
    let currentCaseIndex = 0;

    const taskInfo = resData.length > 0 ? resData[0] : null;
    const testCases = taskInfo && Array.isArray(taskInfo.testCases) ? taskInfo.testCases : [];

    // 提出履歴が0件 かつ 提出コード(text)も空の場合は「未提出」と判定する
    const isUnsubmitted = historyList.length === 0 && !taskInfo?.text;

    if (taskInfo) {
      if (sourcecode) {
        sourcecode.textContent = `年度: ${taskInfo.nendo} / 生徒番号: ${taskInfo.user_id} / 科目: ${taskInfo.kamoku} / 課題番号: ${taskInfo.kadai_no}`;
      }
      if (modelCodeArea) {
        modelCodeArea.textContent = isUnsubmitted
          ? '（未提出のため非表示）'
          : (taskInfo.model_code ?? '（模範ソースコードなし）');
      }
    } else {
      // 権限はあるが、DBにデータが存在しない場合（200 OK で空配列）
      showErrorState('該当するデータがDBに見つかりませんでした', 'データなし');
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

      if (resultArea) {
        if (selectedHistory && Array.isArray(selectedHistory.caseResults)) {
          const caseRes = selectedHistory.caseResults[currentCaseIndex];
          resultArea.textContent = caseRes && caseRes.output != null
            ? caseRes.output
            : '（このケースの実行結果なし）';
        } else if (selectedHistory && selectedHistory.executionResult != null) {
          resultArea.textContent = selectedHistory.executionResult;
        } else {
          resultArea.textContent = taskInfo.kekka ?? '（実行結果なし）';
        }
      }

      if (modelResultArea) {
        if (isUnsubmitted) {
          modelResultArea.textContent = '（未提出のため非表示）';
        } else if (selectedTestCase && selectedTestCase.expected_output != null) {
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

    // ステータスコードに応じたユーザーへの案内表示
    if (error.status === 401) {
      showErrorState('ログインしていないか、セッションが切れました。再度ログインしてください。', '未ログイン');
      // 必要に応じてログイン画面へリダイレクトさせる場合は以下を有効化
      // window.location.href = '/login';
    } else if (error.status === 403) {
      showErrorState('このデータを閲覧する権限がありません（本人または担当クラス以外のデータです）。', 'アクセス権限なし');
    } else if (error.status === 400) {
      showErrorState('検索条件の形式が正しくありません。', 'リクエストエラー');
    } else {
      showErrorState('データの取得中にエラーが発生しました。時間をおいて再度お試しください。', '通信エラー');
    }
  }
}

loadStudentSubmission();
