
const UPLOAD_URL = "http://localhost:8080/Setting/folder-upload";
const TEACHER_CLASSES_URL = "http://localhost:8080/Setting/teacher-classes";
const REGISTER_TASK_URL = "http://localhost:8080/Setting/register-task";

const dropZone = document.getElementById("dropZone");
const folderInput = document.getElementById("folderInput");
const uploadSummary = document.getElementById("uploadSummary");
const targetList = document.getElementById("targetList");
const resultMessage = document.getElementById("resultMessage");
const teacherClassSelect = document.getElementById("taskClass");
const teacherClassMessage = document.getElementById("teacherClassMessage");
const uploadForm = document.getElementById("uploadForm");

// 次画面への移動ボタン
const nextStepArea = document.getElementById("nextStepArea");
const nextStepButton = document.getElementById("nextStepButton");

let currentTempId = null;
let teacherClasses = [];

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

async function loadTeacherClasses() {
    try {
        const response = await fetch(TEACHER_CLASSES_URL, {
            credentials: "include"
        });

        if (!response.ok) {
            throw new Error(
                response.status === 401
                    ? "担当クラスを取得するにはログインが必要です。"
                    : "担当クラスを取得できませんでした。"
            );
        }

        teacherClasses = await response.json();
        teacherClasses.sort(function (left, right) {
            return left.classId.localeCompare(right.classId, "ja") ||
                right.nendo - left.nendo;
        });
        teacherClassSelect.textContent = "";

        const placeholder = document.createElement("option");
        placeholder.value = "";
        placeholder.textContent = "担当クラスを選択してください";
        placeholder.disabled = true;
        placeholder.hidden = true;
        teacherClassSelect.appendChild(placeholder);

        teacherClasses.forEach(function (assignedClass, index) {
            const option = document.createElement("option");
            option.value = String(index);
            option.textContent =
                assignedClass.nendo + "年度 / " + assignedClass.classId;
            teacherClassSelect.appendChild(option);
        });

        teacherClassSelect.disabled = teacherClasses.length === 0;
        if (teacherClasses.length > 0) {
            placeholder.selected = false;
            teacherClassSelect.options[1].selected = true;
        } else {
            placeholder.selected = true;
        }
        teacherClassMessage.textContent = teacherClasses.length > 0
            ? "ログイン中の教師が担当しているクラスから選択してください。"
            : "登録可能な担当クラスがありません。";

    } catch (error) {
        console.error(error);
        teacherClassSelect.disabled = true;
        teacherClassMessage.textContent =
            error.message || "担当クラスを取得できませんでした。";
    }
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

    if (!uploadForm.reportValidity()) {
        return;
    }

    const selectedClasses = Array.from(teacherClassSelect.selectedOptions)
        .filter(function (option) {
            return option.value !== "";
        })
        .map(function (option) {
            return teacherClasses[Number(option.value)];
        })
        .filter(Boolean);

    if (selectedClasses.length === 0) {
        resultMessage.textContent = "担当クラスを選択してください。";
        return;
    }

    nextStepButton.disabled = true;
    resultMessage.textContent = "課題情報と模範解答を登録しています...";

    fetch(REGISTER_TASK_URL, {
        method: "POST",
        credentials: "include",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify({
            classes: selectedClasses.map(function (assignedClass) {
                return {
                    nendo: assignedClass.nendo,
                    classId: assignedClass.classId
                };
            }),
            tempId: currentTempId
        })
    })
        .then(async function (response) {
            const result = await response.json();

            if (!response.ok || !result.success) {
                throw new Error(
                    result.message || "課題を登録できませんでした。"
                );
            }

            return result;
        })
        .then(function (result) {
            const url = new URL("testcase.html", window.location.href);
            url.searchParams.set("tempId", currentTempId);
            window.location.href = url.toString();
        })
        .catch(function (error) {
            console.error(error);
            resultMessage.textContent =
                error.message || "課題登録中にエラーが発生しました。";
            nextStepButton.disabled = false;
        });
});

loadTeacherClasses();
