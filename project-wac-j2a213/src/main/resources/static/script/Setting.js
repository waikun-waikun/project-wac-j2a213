const UPLOAD_URL = "http://localhost:8080/Setting/answer-upload";
const DISCARD_UPLOAD_URL = "http://localhost:8080/Setting/answer-upload";
const TEACHER_CLASSES_URL = "http://localhost:8080/Setting/teacher-classes";
const REGISTER_TASK_URL = "http://localhost:8080/Setting/register-task";
const TARGET_PATTERN = /^.+_ans\.(java|py|sql)$/i;

const dropZone = document.getElementById("dropZone");
const answerFoldersInput = document.getElementById("answerFoldersInput");
const uploadSummary = document.getElementById("uploadSummary");
const targetList = document.getElementById("targetList");
const resultMessage = document.getElementById("resultMessage");
const teacherClassSelect = document.getElementById("taskClass");
const teacherClassMessage = document.getElementById("teacherClassMessage");
const registerTasksButton = document.getElementById("registerTasksButton");
const discardDialog = document.getElementById("discardDialog");
const discardMessage = document.getElementById("discardMessage");
const discardCancelButton = document.getElementById("discardCancelButton");
const discardConfirmButton = document.getElementById("discardConfirmButton");

let teacherClasses = [];
let currentTempId = null;
let currentFileSubjects = {};
let isUploading = false;
let isRegistering = false;

function updateRegisterButton() {
    registerTasksButton.disabled =
        teacherClasses.length === 0 || !currentTempId ||
        isUploading || isRegistering;
    document.querySelectorAll("[data-navigation-path]").forEach(function (button) {
        button.disabled = isUploading || isRegistering;
    });
}

function confirmDiscardOperation(allowUnauthenticated) {
    discardMessage.textContent =
        "現在行っている操作が破棄されます。よろしいですか？";
    discardDialog.showModal();

    return new Promise(function (resolve) {
        let settled = false;
        function settle(discarded) {
            if (settled) {
                return;
            }
            settled = true;
            discardDialog.removeEventListener("close", onDialogClose);
            resolve(discarded);
        }
        function onDialogClose() {
            settle(false);
        }

        discardDialog.addEventListener("close", onDialogClose, { once: true });
        discardCancelButton.onclick = function () {
            settle(false);
            discardDialog.close();
        };
        discardConfirmButton.onclick = async function () {
            discardConfirmButton.disabled = true;
            discardCancelButton.disabled = true;
            try {
                if (currentTempId) {
                    const response = await fetch(
                        DISCARD_UPLOAD_URL + "?tempId=" +
                            encodeURIComponent(currentTempId),
                        {
                            method: "DELETE",
                            credentials: "include"
                        }
                    );
                    const result = await response.json();
                    if (
                        allowUnauthenticated &&
                        (response.status === 401 || response.status === 403)
                    ) {
                        currentTempId = null;
                        settle(true);
                        discardDialog.close();
                        return;
                    }
                    if (!response.ok || !result.success) {
                        throw new Error(
                            result.message || "一時保存ファイルを破棄できませんでした。"
                        );
                    }
                    currentTempId = null;
                }
                settle(true);
                discardDialog.close();
            } catch (error) {
                console.error(error);
                discardMessage.textContent =
                    error.message || "一時保存ファイルを破棄できませんでした。";
            } finally {
                discardConfirmButton.disabled = false;
                discardCancelButton.disabled = false;
            }
        };
    });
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
    return files.map(function (item) {
        const file = item && item.file ? item.file : item;
        const relativePath = item && typeof item.relativePath === "string"
            ? item.relativePath
            : (file.webkitRelativePath || file.name);
        return { file: file, relativePath: relativePath };
    }).filter(function (entry) {
        return TARGET_PATTERN.test(entry.file.name);
    });
}

function readEntry(entry) {
    return new Promise(function (resolve, reject) {
        if (entry.isFile) {
            entry.file(function (file) {
                resolve([{
                    file: file,
                    relativePath: entry.fullPath || file.name
                }]);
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
        return Array.from(dataTransfer.files || []).map(function (file) {
            return {
                file: file,
                relativePath: file.webkitRelativePath || file.name
            };
        });
    }

    const results = await Promise.all(items.map(function (item) {
        const entry = item.webkitGetAsEntry && item.webkitGetAsEntry();
        if (entry) {
            return readEntry(entry);
        }
        const file = item.getAsFile();
        return Promise.resolve(file ? [{
            file: file,
            relativePath: file.webkitRelativePath || file.name
        }] : []);
    }));
    return results.flat();
}

async function uploadFiles(files) {
    if (isUploading || isRegistering) {
        return;
    }

    const targetFiles = getTargetFiles(files);
    if (targetFiles.length === 0) {
        resultMessage.textContent =
            "*_ans.java / *_ans.py / *_ans.sql ファイルを選択してください。";
        return;
    }
    if (currentTempId && !(await confirmDiscardOperation())) {
        return;
    }

    currentTempId = null;
    currentFileSubjects = {};
    targetList.textContent = "";
    uploadSummary.textContent =
        "選択 " + files.length + " 件 / 対象 " + targetFiles.length + " 件";
    resultMessage.textContent = "";
    updateRegisterButton();

    targetFiles.forEach(function (entry) {
        const item = document.createElement("li");
        item.textContent = entry.file.name;
        targetList.appendChild(item);
    });

    const formData = new FormData();
    targetFiles.forEach(function (entry) {
        formData.append("files", entry.file, entry.file.name);
        formData.append("filePaths", entry.relativePath);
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
        if (
            !result.fileSubjects ||
            targetFiles.some(function (entry) {
                return typeof result.fileSubjects[entry.file.name] !== "string";
            })
        ) {
            throw new Error("フォルダー名から科目名を取得できませんでした。");
        }

        currentTempId = result.tempId;
        currentFileSubjects = result.fileSubjects;
        targetList.textContent = "";
        targetFiles.forEach(function (entry) {
            const item = document.createElement("li");
            item.textContent = entry.file.name + " — 科目: " +
                currentFileSubjects[entry.file.name];
            targetList.appendChild(item);
        });
        uploadSummary.textContent =
            "模範解答ファイル " + result.files.length + " 件";
        resultMessage.textContent =
            "科目名を確認して、登録先を選択し「課題を登録」を押してください。";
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

answerFoldersInput.addEventListener("change", function () {
    uploadFiles(Array.from(answerFoldersInput.files));
    answerFoldersInput.value = "";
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
    if (isRegistering || isUploading) {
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
    if (!currentTempId) {
        resultMessage.textContent = "先に模範解答ファイルを選択してください。";
        return;
    }

    isRegistering = true;
    updateRegisterButton();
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
                tempId: currentTempId,
                fileSubjects: currentFileSubjects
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
    } finally {
        isRegistering = false;
        updateRegisterButton();
    }
});

document.querySelectorAll("[data-navigation-path]").forEach(function (button) {
    button.addEventListener("click", async function () {
        if (
            currentTempId &&
            !(await confirmDiscardOperation(
                button.dataset.navigationPath === "/logout"
            ))
        ) {
            return;
        }
        window.location.assign(button.dataset.navigationPath);
    });
});

loadTeacherClasses();
