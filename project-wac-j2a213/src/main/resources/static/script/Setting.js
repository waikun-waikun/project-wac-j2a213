const UPLOAD_URL = "http://localhost:8080/Setting/answer-upload";
const TEACHER_CLASSES_URL = "http://localhost:8080/Setting/teacher-classes";
const REGISTER_TASK_URL = "http://localhost:8080/Setting/register-task";
const TARGET_PATTERN = /^.+_ans\.(java|py|sql)$/i;

const dropZone = document.getElementById("dropZone");
const answerFilesInput = document.getElementById("answerFilesInput");
const uploadSummary = document.getElementById("uploadSummary");
const targetList = document.getElementById("targetList");
const resultMessage = document.getElementById("resultMessage");
const teacherClassSelect = document.getElementById("taskClass");
const teacherClassMessage = document.getElementById("teacherClassMessage");
const registerTasksButton = document.getElementById("registerTasksButton");

let teacherClasses = [];
let currentTempId = null;
let isUploading = false;

function updateRegisterButton() {
    registerTasksButton.disabled =
        teacherClasses.length === 0 || !currentTempId || isUploading;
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
            teacherClassSelect.options[1].selected = true;
        } else {
            placeholder.selected = true;
        }
        teacherClassMessage.textContent = teacherClasses.length > 0
            ? "登録先を選択してください。"
            : "登録可能な担当クラスがありません。";
        updateRegisterButton();
    } catch (error) {
        console.error(error);
        teacherClassSelect.disabled = true;
        teacherClassMessage.textContent =
            error.message || "担当クラスを取得できませんでした。";
        updateRegisterButton();
    }
}

function getTargetFiles(files) {
    return files.filter(function (file) {
        return TARGET_PATTERN.test(file.name);
    });
}

function readEntry(entry) {
    return new Promise(function (resolve, reject) {
        if (entry.isFile) {
            entry.file(function (file) {
                resolve([file]);
            }, reject);
            return;
        }

        if (!entry.isDirectory) {
            resolve([]);
            return;
        }

        const reader = entry.createReader();
        const entries = [];
        function readAll() {
            reader.readEntries(function (batch) {
                if (batch.length > 0) {
                    entries.push(...batch);
                    readAll();
                    return;
                }

                Promise.all(entries.map(readEntry)).then(function (results) {
                    resolve(results.flat());
                }).catch(reject);
            }, reject);
        }
        readAll();
    });
}

async function filesFromDrop(dataTransfer) {
    const items = Array.from(dataTransfer.items || []);
    if (items.length === 0) {
        return Array.from(dataTransfer.files || []);
    }

    const results = await Promise.all(items.map(function (item) {
        const entry = item.webkitGetAsEntry && item.webkitGetAsEntry();
        if (entry) {
            return readEntry(entry);
        }
        const file = item.getAsFile();
        return Promise.resolve(file ? [file] : []);
    }));
    return results.flat();
}

async function uploadFiles(files) {
    if (isUploading) {
        return;
    }

    const targetFiles = getTargetFiles(files);
    currentTempId = null;
    targetList.textContent = "";
    uploadSummary.textContent =
        "選択 " + files.length + " 件 / 対象 " + targetFiles.length + " 件";
    resultMessage.textContent = "";
    updateRegisterButton();

    if (targetFiles.length === 0) {
        resultMessage.textContent =
            "*_ans.java / *_ans.py / *_ans.sql ファイルを選択してください。";
        return;
    }

    targetFiles.forEach(function (file) {
        const item = document.createElement("li");
        item.textContent = file.name;
        targetList.appendChild(item);
    });

    const formData = new FormData();
    targetFiles.forEach(function (file) {
        formData.append("files", file, file.name);
    });

    isUploading = true;
    dropZone.setAttribute("aria-busy", "true");
    updateRegisterButton();
    resultMessage.textContent = "ファイルを確認しています...";

    try {
        const response = await fetch(UPLOAD_URL, {
            method: "POST",
            credentials: "include",
            body: formData
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(
                result.message || "ファイルをアップロードできませんでした。"
            );
        }

        currentTempId = result.tempId;
        uploadSummary.textContent =
            "模範解答ファイル " + result.files.length + " 件";
        resultMessage.textContent = "登録先を確認して「課題を登録」を押してください。";
    } catch (error) {
        console.error(error);
        targetList.textContent = "";
        currentTempId = null;
        resultMessage.textContent =
            error.message || "ファイルをアップロードできませんでした。";
    } finally {
        isUploading = false;
        dropZone.removeAttribute("aria-busy");
        updateRegisterButton();
    }
}

answerFilesInput.addEventListener("change", function () {
    uploadFiles(Array.from(answerFilesInput.files));
    answerFilesInput.value = "";
});

dropZone.addEventListener("dragover", function (event) {
    event.preventDefault();
    dropZone.classList.add("is-dragover");
});

dropZone.addEventListener("dragleave", function (event) {
    event.preventDefault();
    if (!dropZone.contains(event.relatedTarget)) {
        dropZone.classList.remove("is-dragover");
    }
});

dropZone.addEventListener("drop", async function (event) {
    event.preventDefault();
    dropZone.classList.remove("is-dragover");
    try {
        const files = await filesFromDrop(event.dataTransfer);
        await uploadFiles(files);
    } catch (error) {
        console.error(error);
        resultMessage.textContent = "ドロップしたファイルを読み込めませんでした。";
    }
});

registerTasksButton.addEventListener("click", async function () {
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
    if (!currentTempId) {
        resultMessage.textContent = "先に模範解答ファイルを選択してください。";
        return;
    }

    registerTasksButton.disabled = true;
    resultMessage.textContent = "課題を登録しています...";

    try {
        const response = await fetch(REGISTER_TASK_URL, {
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
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(
                result.message || "課題を登録できませんでした。"
            );
        }
        if (
            !Array.isArray(result.answerFileIds) ||
            result.answerFileIds.length === 0
        ) {
            throw new Error("登録された模範解答ファイルがありません。");
        }

        const url = new URL("/testcase.html", window.location.origin);
        result.answerFileIds.forEach(function (answerFileId) {
            url.searchParams.append("answerFileIds", answerFileId);
        });
        window.location.href = url.toString();
    } catch (error) {
        console.error(error);
        resultMessage.textContent =
            error.message || "課題登録中にエラーが発生しました。";
        updateRegisterButton();
    }
});

loadTeacherClasses();
