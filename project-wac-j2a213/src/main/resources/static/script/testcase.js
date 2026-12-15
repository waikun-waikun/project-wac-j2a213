"use strict";

const FILE_LIST_URL = "http://localhost:8080/Setting/testcases/files";
const TESTCASES_URL = "http://localhost:8080/Setting/testcases";
const SAVE_URL = "http://localhost:8080/Setting/testcases/save";
const RUN_URL = "http://localhost:8080/Setting/testcases/run";
const COMPLETE_URL = "http://localhost:8080/Setting/testcases/complete";
const DISCARD_URL = "http://localhost:8080/Setting/testcases/discard";

const uploadInfo = document.getElementById("uploadInfo");
const answerFileTable = document.getElementById("answerFileTable");
const answerFileTableBody = document.getElementById("answerFileTableBody");
const selectedFile = document.getElementById("selectedFile");
const testcaseList = document.getElementById("testcaseList");
const resultMessage = document.getElementById("resultMessage");
const runAnswerButton = document.getElementById("runAnswerButton");
const saveTestcasesButton = document.getElementById("saveTestcasesButton");
const finishTestcasesButton = document.getElementById("finishTestcasesButton");
const discardDialog = document.getElementById("discardDialog");
const discardMessage = document.getElementById("discardMessage");
const discardCancelButton = document.getElementById("discardCancelButton");
const discardConfirmButton = document.getElementById("discardConfirmButton");
const answerFileIds = new URLSearchParams(window.location.search)
    .getAll("answerFileIds")
    .map(Number)
    .filter(function (answerFileId) {
        return Number.isInteger(answerFileId) && answerFileId > 0;
    });

let answerFiles = [];
let selectedFileIndex = -1;
let isCompleting = false;
let isSavingOrRunning = false;
const testcaseDrafts = new Map();
const dirtyAnswerFileIds = new Set();

function createEmptyTestcase() {
    return {
        args: [],
        stdin: "",
        stdinLines: [""],
        expectedOutput: "",
        isPublic: true
    };
}

function markCurrentFileDirty() {
    if (selectedFileIndex >= 0 && answerFiles[selectedFileIndex]) {
        dirtyAnswerFileIds.add(answerFiles[selectedFileIndex].answerFileId);
    }
}

function updateActionButtons() {
    const file = answerFiles[selectedFileIndex];
    const hasDraft = file && testcaseDrafts.has(file.answerFileId);
    const isBusy = isCompleting || isSavingOrRunning;
    runAnswerButton.disabled = isBusy || !hasDraft ||
        file.extension === "sql" || currentTestcases().length === 0;
    saveTestcasesButton.disabled = isBusy || !hasDraft;
    finishTestcasesButton.disabled = isBusy || answerFiles.length === 0;
    document.querySelectorAll("[data-navigation-path]").forEach(function (button) {
        button.disabled = isBusy;
    });
}

function normalizeAnswerFiles(files) {
    if (!Array.isArray(files)) {
        throw new Error("模範解答ファイル一覧の形式が正しくありません。");
    }

    return files.map(function (file) {
        if (
            !file ||
            !Number.isInteger(file.answerFileId) ||
            typeof file.fileName !== "string" ||
            typeof file.filePath !== "string" ||
            !/^.+_ans\.(java|py|sql)$/i.test(file.fileName)
        ) {
            throw new Error("不正な模範解答ファイル情報が含まれています。");
        }

        return {
            answerFileId: file.answerFileId,
            fileName: file.fileName,
            filePath: file.filePath,
            extension: file.extension,
            nendo: file.nendo,
            classId: file.classId,
            kamoku: file.kamoku,
            kadaiName: file.kadaiName
        };
    });
}

function createField(labelText, control) {
    const field = document.createElement("label");
    field.className = "testcase-field";

    const label = document.createElement("span");
    label.textContent = labelText;
    field.appendChild(label);
    field.appendChild(control);
    return field;
}

function createTextarea(value, onInput, placeholder) {
    const textarea = document.createElement("textarea");
    textarea.value = value || "";
    textarea.placeholder = placeholder;
    textarea.addEventListener("input", function () {
        onInput(textarea.value);
    });
    return textarea;
}

function renderTestcases(file) {
    const testcases = testcaseDrafts.get(file.answerFileId) || [];
    testcaseList.textContent = "";

    if (testcases.length === 0) {
        const message = document.createElement("p");
        message.textContent =
            "テストケースはありません。必要な場合は追加してください。";
        testcaseList.appendChild(message);
    }

    testcases.forEach(function (testcase, index) {
        const editor = document.createElement("section");
        const heading = document.createElement("h3");
        const fields = document.createElement("div");
        const visibilityLabel = document.createElement("label");
        const visibilityInput = document.createElement("input");
        const visibilityText = document.createElement("span");
        const actions = document.createElement("div");
        const removeButton = document.createElement("button");

        editor.className = "testcase-editor";
        heading.textContent = "テストケース " + (index + 1);
        fields.className = "testcase-fields";

        if (file.extension === "sql") {
            const inputSection = document.createElement("section");
            const inputHeading = document.createElement("h4");
            const setup = createTextarea(
                testcase.stdin,
                function (value) {
                    testcase.stdin = value;
                },
                "例: テスト用レコードを作成するSQL"
            );
            inputSection.className = "testcase-input-section";
            inputHeading.textContent = "入力";
            inputSection.appendChild(inputHeading);
            inputSection.appendChild(
                createField("テスト用データ（初期化SQL）", setup)
            );
            fields.appendChild(inputSection);
        } else {
            const inputSection = document.createElement("section");
            const inputHeading = document.createElement("h4");
            const argumentGroup = document.createElement("div");
            const argumentHeading = document.createElement("h5");
            const argumentHelp = document.createElement("p");
            const stdinGroup = document.createElement("div");
            const stdinHeading = document.createElement("h5");
            const stdinHelp = document.createElement("p");
            const stdinRows = document.createElement("div");

            inputSection.className = "testcase-input-section";
            inputHeading.textContent = "入力";
            argumentGroup.className = "testcase-input-group";
            argumentHeading.textContent = "コマンドライン引数";
            argumentHelp.className = "testcase-help";
            argumentHelp.textContent =
                "引数1はJavaの args[0] / Pythonの sys.argv[1] に渡ります。引数番号順に対応します。";
            stdinGroup.className = "testcase-input-group";
            stdinHeading.textContent = "標準入力";
            stdinHelp.className = "testcase-help";
            stdinHelp.textContent =
                "1行目からプログラムが標準入力から読む順に入力してください。JavaのScanner/BufferedReaderやPythonのinput()が読み取ります。各行がどの変数に入るかは、プログラムの読み取り順で決まります。";
            stdinRows.className = "testcase-stdin-rows";
            inputSection.appendChild(inputHeading);
            argumentGroup.appendChild(argumentHeading);
            argumentGroup.appendChild(argumentHelp);

            const args = Array.isArray(testcase.args) ? testcase.args : [];
            args.forEach(function (argument, argumentIndex) {
                const argumentInput = document.createElement("input");
                const argumentField = document.createElement("div");
                const argumentLabel = document.createElement("span");
                const argumentMapping = document.createElement("small");
                const removeArgument = document.createElement("button");

                argumentField.className = "testcase-field";
                argumentLabel.textContent =
                    "コマンドライン引数 " + (argumentIndex + 1);
                argumentMapping.textContent = argumentIndex === 0
                    ? "Java: args[0] / Python: sys.argv[1]"
                    : "Java: args[" + argumentIndex + "] / Python: sys.argv[" +
                        (argumentIndex + 1) + "]";
                argumentInput.type = "text";
                argumentInput.value = argument;
                argumentInput.addEventListener("input", function () {
                    testcase.args[argumentIndex] = argumentInput.value;
                });
                removeArgument.type = "button";
                removeArgument.textContent = "引数を削除";
                removeArgument.addEventListener("click", function () {
                    testcase.args.splice(argumentIndex, 1);
                    markCurrentFileDirty();
                    renderTestcases(file);
                });
                argumentField.appendChild(argumentLabel);
                argumentField.appendChild(argumentMapping);
                argumentField.appendChild(argumentInput);
                argumentField.appendChild(removeArgument);
                argumentGroup.appendChild(argumentField);
            });

            const addArgument = document.createElement("button");
            addArgument.type = "button";
            addArgument.textContent = "引数を追加";
            addArgument.addEventListener("click", function () {
                testcase.args.push("");
                markCurrentFileDirty();
                renderTestcases(file);
            });
            argumentGroup.appendChild(addArgument);

            const stdinLines = Array.isArray(testcase.stdinLines)
                ? testcase.stdinLines
                : (testcase.stdinLines = (testcase.stdin || "").split(/\r\n?|\n/));
            stdinLines.forEach(function (line, lineIndex) {
                const row = document.createElement("div");
                const lineInput = document.createElement("input");
                const lineField = document.createElement("div");
                const lineLabel = document.createElement("span");
                const removeLine = document.createElement("button");

                row.className = "testcase-input-row";
                lineField.className = "testcase-field";
                lineLabel.textContent = "標準入力 行" + (lineIndex + 1);
                lineInput.type = "text";
                lineInput.value = line;
                lineInput.placeholder = "この行でプログラムに渡す値";
                lineInput.addEventListener("input", function () {
                    testcase.stdinLines[lineIndex] = lineInput.value;
                });
                removeLine.type = "button";
                removeLine.textContent = "行を削除";
                removeLine.disabled = stdinLines.length <= 1;
                removeLine.addEventListener("click", function () {
                    testcase.stdinLines.splice(lineIndex, 1);
                    markCurrentFileDirty();
                    renderTestcases(file);
                });
                lineField.appendChild(lineLabel);
                lineField.appendChild(lineInput);
                row.appendChild(lineField);
                row.appendChild(removeLine);
                stdinRows.appendChild(row);
            });

            const addStdinLine = document.createElement("button");
            addStdinLine.type = "button";
            addStdinLine.textContent = "標準入力を追加";
            addStdinLine.addEventListener("click", function () {
                testcase.stdinLines.push("");
                markCurrentFileDirty();
                renderTestcases(file);
            });

            stdinGroup.appendChild(stdinHeading);
            stdinGroup.appendChild(stdinHelp);
            stdinGroup.appendChild(stdinRows);
            stdinGroup.appendChild(addStdinLine);
            inputSection.appendChild(argumentGroup);
            inputSection.appendChild(stdinGroup);
            fields.appendChild(inputSection);
        }

        const expectedOutput = createTextarea(
            testcase.expectedOutput,
            function (value) {
                testcase.expectedOutput = value;
            },
            "模範解答の期待出力"
        );
        const outputSection = document.createElement("section");
        const outputHeading = document.createElement("h4");
        outputSection.className = "testcase-output-section";
        outputHeading.textContent = "期待出力";
        outputSection.appendChild(outputHeading);
        outputSection.appendChild(createField("模範解答が出力する内容", expectedOutput));
        fields.appendChild(outputSection);

        visibilityLabel.className = "testcase-visibility";
        visibilityInput.type = "checkbox";
        visibilityInput.checked = testcase.isPublic;
        visibilityInput.addEventListener("change", function () {
            testcase.isPublic = visibilityInput.checked;
        });
        visibilityText.textContent = "公開する";
        visibilityLabel.appendChild(visibilityInput);
        visibilityLabel.appendChild(visibilityText);

        actions.className = "testcase-actions";
        removeButton.type = "button";
        removeButton.textContent = "このテストケースを削除";
        removeButton.addEventListener("click", function () {
            testcases.splice(index, 1);
            markCurrentFileDirty();
            renderTestcases(file);
        });
        actions.appendChild(removeButton);

        editor.appendChild(heading);
        editor.appendChild(fields);
        editor.appendChild(visibilityLabel);
        editor.appendChild(actions);
        testcaseList.appendChild(editor);
    });

    const addTestcase = document.createElement("button");
    addTestcase.type = "button";
    addTestcase.className = "testcase-list-actions";
    addTestcase.textContent = "テストケースを追加";
    addTestcase.disabled = testcases.length >= 5;
    addTestcase.addEventListener("click", function () {
        if (testcases.length < 5) {
            testcases.push(createEmptyTestcase());
            markCurrentFileDirty();
            renderTestcases(file);
        }
    });
    testcaseList.appendChild(addTestcase);
    updateActionButtons();
}

testcaseList.addEventListener("input", markCurrentFileDirty);
testcaseList.addEventListener("change", markCurrentFileDirty);

function updateSelectedRow() {
    const rows = answerFileTableBody.querySelectorAll(".answer-file-row");
    const buttons = answerFileTableBody.querySelectorAll(".answer-file-button");
    rows.forEach(function (row, rowIndex) {
        const isSelected = rowIndex === selectedFileIndex;
        row.classList.toggle("is-selected", isSelected);
        buttons[rowIndex].setAttribute("aria-pressed", String(isSelected));
    });
}

async function selectFile(index, moveFocus) {
    if (index < 0 || index >= answerFiles.length) {
        return;
    }

    selectedFileIndex = index;
    updateSelectedRow();
    const file = answerFiles[index];
    const fileId = file.answerFileId;
    selectedFile.textContent =
        file.fileName + " / " + file.nendo + "年度・" + file.classId +
        " / " + file.kamoku + "・" + file.kadaiName;
    testcaseList.textContent = "保存済みテストケースを読み込んでいます...";
    updateActionButtons();
    resultMessage.textContent = "";

    if (moveFocus) {
        answerFileTableBody.querySelectorAll(".answer-file-button")[index].focus();
    }

    if (testcaseDrafts.has(fileId)) {
        renderTestcases(file);
        resultMessage.textContent = "テストケースを表示しました。";
        return;
    }

    try {
        const url = new URL(TESTCASES_URL);
        url.searchParams.set("answerFileId", String(fileId));
        const response = await fetch(url, { credentials: "include" });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || "テストケースを読み込めませんでした。");
        }
        if (
            selectedFileIndex !== index ||
            answerFiles[selectedFileIndex].answerFileId !== fileId
        ) {
            return;
        }

        const saved = savedTestcasesFromResponse(result.answerFile);
        testcaseDrafts.set(fileId, saved);
        renderTestcases(file);
        resultMessage.textContent = "テストケースを読み込みました。";
    } catch (error) {
        console.error(error);
        testcaseList.textContent = "";
        resultMessage.textContent = error.message || "通信中にエラーが発生しました。";
    }
}

function renderAnswerFiles(files) {
    answerFiles = files;
    selectedFileIndex = -1;
    answerFileTableBody.textContent = "";
    updateActionButtons();

    if (answerFiles.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 2;
        cell.textContent = "登録済みの模範解答ファイルがありません。";
        row.appendChild(cell);
        answerFileTableBody.appendChild(row);
        return;
    }

    answerFiles.forEach(function (file, index) {
        const row = document.createElement("tr");
        const fileNameCell = document.createElement("td");
        const extensionCell = document.createElement("td");
        const fileButton = document.createElement("button");

        row.className = "answer-file-row";
        fileButton.type = "button";
        fileButton.className = "answer-file-button";
        fileButton.textContent = file.fileName + " — " +
            file.nendo + "年度・" + file.classId;
        fileButton.setAttribute("aria-pressed", "false");
        fileButton.addEventListener("click", function () {
            selectFile(index, false);
        });
        fileNameCell.appendChild(fileButton);
        extensionCell.textContent = file.extension.toUpperCase();
        row.appendChild(fileNameCell);
        row.appendChild(extensionCell);
        answerFileTableBody.appendChild(row);
    });
}

function currentTestcases() {
    if (selectedFileIndex < 0) {
        return [];
    }
    const file = answerFiles[selectedFileIndex];
    return testcaseDrafts.get(file.answerFileId) || [];
}

function toRequestBody() {
    const file = answerFiles[selectedFileIndex];
    return {
        answerFileId: file.answerFileId,
        testcases: mapTestcasesToRequest(file, currentTestcases())
    };
}

function mapTestcasesToRequest(file, testcases) {
    return testcases.map(function (testcase) {
        return {
            args: file.extension === "sql" ? [] : testcase.args,
            stdin: file.extension === "sql"
                ? testcase.stdin
                : (testcase.stdinLines || [testcase.stdin || ""]).join("\n"),
            expectedOutput: testcase.expectedOutput,
            isPublic: testcase.isPublic
        };
    });
}

async function saveTestcases() {
    if (isSavingOrRunning || isCompleting) {
        return;
    }
    const requestBody = toRequestBody();
    const requestedFileId = requestBody.answerFileId;
    isSavingOrRunning = true;
    updateActionButtons();
    resultMessage.textContent = "テストケースを保存しています...";
    try {
        const response = await fetch(SAVE_URL, {
            method: "POST",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || "テストケースを保存できませんでした。");
        }
        dirtyAnswerFileIds.delete(requestedFileId);
        if (
            selectedFileIndex >= 0 &&
            answerFiles[selectedFileIndex].answerFileId === requestedFileId
        ) {
            resultMessage.textContent = result.message;
        }
    } catch (error) {
        console.error(error);
        if (
            selectedFileIndex >= 0 &&
            answerFiles[selectedFileIndex].answerFileId === requestedFileId
        ) {
            resultMessage.textContent =
                error.message || "通信中にエラーが発生しました。";
        }
    } finally {
        isSavingOrRunning = false;
        updateActionButtons();
    }
}

async function generateExpectedOutputs() {
    if (isSavingOrRunning || isCompleting) {
        return;
    }
    const requestBody = toRequestBody();
    const requestedFileId = requestBody.answerFileId;
    isSavingOrRunning = true;
    updateActionButtons();
    resultMessage.textContent = "模範解答を実行しています...";
    try {
        const response = await fetch(RUN_URL, {
            method: "POST",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || "模範解答を実行できませんでした。");
        }
        if (
            selectedFileIndex < 0 ||
            answerFiles[selectedFileIndex].answerFileId !== requestedFileId
        ) {
            return;
        }
        const testcases = currentTestcases();
        result.expectedOutputs.forEach(function (output, index) {
            testcases[index].expectedOutput = output;
        });
        markCurrentFileDirty();
        renderTestcases(answerFiles[selectedFileIndex]);
        resultMessage.textContent =
            "模範解答を実行し、期待出力を入力欄に反映しました。保存してください。";
    } catch (error) {
        console.error(error);
        if (
            selectedFileIndex >= 0 &&
            answerFiles[selectedFileIndex].answerFileId === requestedFileId
        ) {
            resultMessage.textContent =
                error.message || "通信中にエラーが発生しました。";
        }
    } finally {
        isSavingOrRunning = false;
        updateActionButtons();
    }
}

function savedTestcasesFromResponse(answerFile) {
    return answerFile.testcases.map(function (testcase) {
        return {
            args: Array.isArray(testcase.args) ? testcase.args.slice() : [],
            stdin: testcase.stdin || "",
            stdinLines: (testcase.stdin || "").split(/\r\n?|\n/),
            expectedOutput: testcase.expectedOutput || "",
            isPublic: testcase.isPublic
        };
    });
}

async function loadAllTestcaseDrafts() {
    await Promise.all(answerFiles.map(async function (file) {
        if (testcaseDrafts.has(file.answerFileId)) {
            return;
        }
        const url = new URL(TESTCASES_URL);
        url.searchParams.set("answerFileId", String(file.answerFileId));
        const response = await fetch(url, { credentials: "include" });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(
                file.fileName + " のテストケースを読み込めませんでした: " +
                    (result.message || "通信に失敗しました。")
            );
        }
        testcaseDrafts.set(
            file.answerFileId,
            savedTestcasesFromResponse(result.answerFile)
        );
    }));
}

async function focusCompletionIssue(issue) {
    const fileIndex = answerFiles.findIndex(function (file) {
        return file.answerFileId === issue.answerFileId;
    });
    if (fileIndex < 0) {
        return;
    }

    await selectFile(fileIndex, true);
    const file = answerFiles[fileIndex];
    let testcases = testcaseDrafts.get(file.answerFileId) || [];
    if (testcases.length === 0) {
        testcases = [createEmptyTestcase()];
    }
    const requiredCount = Number.isInteger(issue.requiredArgumentCount)
        ? issue.requiredArgumentCount
        : 0;
    while (testcases[0].args.length < requiredCount) {
        testcases[0].args.push("");
    }
    testcaseDrafts.set(file.answerFileId, testcases);
    dirtyAnswerFileIds.add(file.answerFileId);
    renderTestcases(file);
    resultMessage.textContent = issue.message;

    const input = file.extension === "sql"
        ? testcaseList.querySelector("textarea")
        : testcaseList.querySelector(
            ".testcase-input-group input[type='text']"
        );
    if (input) {
        input.focus();
    }
}

async function completeTestcases() {
    if (isCompleting || isSavingOrRunning || answerFiles.length === 0) {
        return;
    }

    isCompleting = true;
    updateActionButtons();
    resultMessage.textContent = "すべての模範解答を確認・実行しています...";

    try {
        await loadAllTestcaseDrafts();
        const requestBody = {
            files: answerFiles.map(function (file) {
                return {
                    answerFileId: file.answerFileId,
                    testcases: mapTestcasesToRequest(
                        file,
                        testcaseDrafts.get(file.answerFileId) || []
                    )
                };
            })
        };
        const response = await fetch(COMPLETE_URL, {
            method: "POST",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        const result = await response.json();
        if (!response.ok || !result.success) {
            if (Array.isArray(result.issues) && result.issues.length > 0) {
                await focusCompletionIssue(result.issues[0]);
            }
            throw new Error(result.message || "課題設定を完了できませんでした。");
        }

        dirtyAnswerFileIds.clear();
        resultMessage.textContent = result.message;
        window.location.assign("/submission_teacher");
    } catch (error) {
        console.error(error);
        resultMessage.textContent =
            error.message || "課題設定を完了できませんでした。";
    } finally {
        isCompleting = false;
        updateActionButtons();
    }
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
                const response = await fetch(DISCARD_URL, {
                    method: "DELETE",
                    credentials: "include"
                });
                const result = await response.json();
                if (
                    allowUnauthenticated &&
                    (response.status === 401 || response.status === 403)
                ) {
                    dirtyAnswerFileIds.clear();
                    settle(true);
                    discardDialog.close();
                    return;
                }
                if (!response.ok || !result.success) {
                    throw new Error(
                        result.message || "現在の課題設定を破棄できませんでした。"
                    );
                }
                dirtyAnswerFileIds.clear();
                settle(true);
                discardDialog.close();
            } catch (error) {
                console.error(error);
                discardMessage.textContent =
                    error.message || "現在の課題設定を破棄できませんでした。";
            } finally {
                discardConfirmButton.disabled = false;
                discardCancelButton.disabled = false;
            }
        };
    });
}

document.querySelectorAll("[data-navigation-path]").forEach(function (button) {
    button.addEventListener("click", async function () {
        if (!(await confirmDiscardOperation(
            button.dataset.navigationPath === "/logout"
        ))) {
            return;
        }
        window.location.assign(button.dataset.navigationPath);
    });
});

answerFileTable.addEventListener("keydown", function (event) {
    if (
        (event.key !== "ArrowUp" && event.key !== "ArrowDown") ||
        answerFiles.length === 0
    ) {
        return;
    }

    event.preventDefault();
    const direction = event.key === "ArrowDown" ? 1 : -1;
    const nextIndex = selectedFileIndex === -1
        ? (direction > 0 ? 0 : answerFiles.length - 1)
        : Math.max(0, Math.min(
            answerFiles.length - 1,
            selectedFileIndex + direction
        ));
    selectFile(nextIndex, true);
});

saveTestcasesButton.addEventListener("click", saveTestcases);
runAnswerButton.addEventListener("click", generateExpectedOutputs);
finishTestcasesButton.addEventListener("click", completeTestcases);

async function loadFiles() {
    if (answerFileIds.length === 0) {
        uploadInfo.textContent = "課題登録情報が指定されていません。";
        resultMessage.textContent =
            "課題設定画面から課題を登録してください。";
        renderAnswerFiles([]);
        return;
    }

    uploadInfo.textContent = "登録した模範解答ファイルを取得しています...";
    try {
        const url = new URL(FILE_LIST_URL);
        answerFileIds.forEach(function (answerFileId) {
            url.searchParams.append("answerFileIds", answerFileId);
        });
        const response = await fetch(url, { credentials: "include" });
        const result = await response.json();
        if (!response.ok || !result.success) {
            throw new Error(result.message || "ファイル一覧を取得できませんでした。");
        }

        const files = normalizeAnswerFiles(result.files);
        uploadInfo.textContent =
            "今回登録した模範解答ファイル: " + files.length + "件";
        renderAnswerFiles(files);
        resultMessage.textContent = files.length > 0
            ? "テストケースを設定するファイルを選択してください。"
            : "登録した模範解答ファイルを取得できませんでした。";
    } catch (error) {
        console.error(error);
        uploadInfo.textContent = "課題登録情報を取得できませんでした。";
        resultMessage.textContent =
            error.message || "通信中にエラーが発生しました。";
        renderAnswerFiles([]);
    }
}

loadFiles();
