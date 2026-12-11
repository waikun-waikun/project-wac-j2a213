
const UPLOAD_URL = "http://localhost:8080/Setting/folder-upload";

const dropZone = document.getElementById("dropZone");
const folderInput = document.getElementById("folderInput");
const uploadSummary = document.getElementById("uploadSummary");
const targetList = document.getElementById("targetList");
const resultMessage = document.getElementById("resultMessage");

// 次画面への移動ボタン
const nextStepArea = document.getElementById("nextStepArea");
const nextStepButton = document.getElementById("nextStepButton");

let currentTempId = null;

// 課題ファイルの判定条件
const TARGET_PATTERN = /^.+_ans\.(java|py|sql)$/i;


// 課題ファイルかどうか判定
function isTargetFile(file) {
    const relativePath = getRelativePath(file);
    const fileName = relativePath.split("/").pop();

    return TARGET_PATTERN.test(fileName);
}


// ファイルの相対パスを取得
function getRelativePath(file) {
    return (
        file.relativePath ||
        file.webkitRelativePath ||
        file.name
    ).replace(/\\/g, "/");
}


// フォルダー選択
folderInput.addEventListener("change", function () {

    const files = Array.from(folderInput.files);

    if (files.length > 0) {
        uploadFolder(files);
    }

    folderInput.value = "";
});


// ドラッグ中
dropZone.addEventListener("dragover", function (e) {
    e.preventDefault();
    dropZone.classList.add("is-dragover");
});


// ドラッグ領域から離れたとき
dropZone.addEventListener("dragleave", function (e) {
    e.preventDefault();

    if (!dropZone.contains(e.relatedTarget)) {
        dropZone.classList.remove("is-dragover");
    }
});


// ドロップされたとき
dropZone.addEventListener("drop", function (e) {

    e.preventDefault();
    dropZone.classList.remove("is-dragover");

    const items = Array.from(e.dataTransfer.items);
    const files = [];

    const promises = items.map(function (item) {

        const entry = item.webkitGetAsEntry();

        if (entry) {
            return readEntry(entry, "").then(function (result) {
                files.push(...result);
            });
        }

        const file = item.getAsFile();

        if (file) {
            files.push(file);
        }

        return Promise.resolve();
    });

    Promise.all(promises)
        .then(function () {

            if (files.length === 0) {
                resultMessage.textContent =
                    "ファイルを取得できませんでした。";
                return;
            }

            uploadFolder(files);
        })
        .catch(function (error) {
            console.error(error);
            resultMessage.textContent =
                "フォルダー内のファイル取得に失敗しました。";
        });
});


// フォルダー内のファイルを再帰的に取得
function readEntry(entry, parentPath) {

    return new Promise(function (resolve, reject) {

        if (entry.isFile) {

            entry.file(function (file) {
                file.relativePath = parentPath + file.name;
                resolve([file]);
            }, reject);

        } else if (entry.isDirectory) {

            const reader = entry.createReader();
            const allEntries = [];

            function readAll() {

                reader.readEntries(function (entries) {

                    if (entries.length === 0) {

                        Promise.all(
                            allEntries.map(function (child) {
                                return readEntry(
                                    child,
                                    parentPath + entry.name + "/"
                                );
                            })
                        )
                        .then(function (results) {
                            resolve(results.flat());
                        })
                        .catch(reject);

                    } else {

                        allEntries.push(...entries);
                        readAll();
                    }

                }, reject);
            }

            readAll();

        } else {

            resolve([]);
        }
    });
}


// 課題ファイルだけをサーバーへ送信
async function uploadFolder(files) {

    targetList.textContent = "";
    uploadSummary.textContent = "";
    resultMessage.textContent = "";

    currentTempId = null;

    // 前回のボタンを非表示にする
    nextStepArea.hidden = true;

    // ブラウザー側で課題ファイルだけ抽出
    const targetFiles = files.filter(isTargetFile);

    uploadSummary.textContent =
        "確認したファイル：" + files.length + "件 / " +
        "抽出された課題ファイル：" + targetFiles.length + "件";

    // 課題ファイルが存在しない場合
    if (targetFiles.length === 0) {

        resultMessage.textContent =
            "_ans が付いた課題ファイルは見つかりませんでした。";

        return;
    }

    // 抽出された課題ファイルだけ画面に表示
    targetFiles.forEach(function (file) {

        const li = document.createElement("li");
        li.textContent = getRelativePath(file);

        targetList.appendChild(li);
    });

    resultMessage.textContent =
        "課題ファイルだけをサーバーへ送信しています...";

    const formData = new FormData();

    targetFiles.forEach(function (file) {

        formData.append("files", file);

        formData.append(
            "relativePaths",
            getRelativePath(file)
        );
    });

    try {

        const response = await fetch(UPLOAD_URL, {
            method: "POST",
            body: formData
        });

        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(
                result.message || "課題ファイルの送信に失敗しました。"
            );
        }

        currentTempId = result.tempId;

        // サーバー側の検査結果で一覧を更新
        targetList.textContent = "";

        result.targets.forEach(function (target) {

            const li = document.createElement("li");
            li.textContent = target.relativePath;

            targetList.appendChild(li);
        });

        uploadSummary.textContent =
            "確認したファイル：" + files.length + "件 / " +
            "送信した課題ファイル：" + result.receivedCount + "件 / " +
            "サーバーで確認された課題ファイル：" + result.targetCount + "件";

        if (result.targetCount === 0) {

            resultMessage.textContent =
                "サーバー側で課題ファイルを確認できませんでした。";

        } else {

            resultMessage.textContent =
                "抽出が完了しました。内容を確認してください。";

            // 次画面へのボタンを表示
            nextStepArea.hidden = false;
        }

    } catch (error) {

        console.error(error);

        resultMessage.textContent =
            error.message || "通信中にエラーが発生しました。";

        nextStepArea.hidden = true;
    }
}


// 次画面へ移動
nextStepButton.addEventListener("click", function () {

    if (!currentTempId) {
        resultMessage.textContent =
            "一時保存IDが取得できていません。";
        return;
    }

    // Setting.htmlと同じフォルダーにあるtestcase.htmlへ移動
    const url = new URL(
        "testcase.html",
        window.location.href
    );

    // tempIdをURLに付けて次画面へ渡す
    url.searchParams.set("tempId", currentTempId);

    window.location.href = url.toString();
});
