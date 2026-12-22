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
const showSourceCodeButton = document.getElementById("showSourceCodeButton");
const sourceCodeDialog = document.getElementById("sourceCodeDialog");
const closeSourceCodeButton = document.getElementById("closeSourceCodeButton");
const sourceCodeContent = document.getElementById("sourceCodeContent");
const sourceCodeLanguage = document.getElementById("sourceCodeLanguage");
const pageParameters = new URLSearchParams(window.location.search);
const tempId = pageParameters.get("tempId");
const directAnswerFileId = pageParameters
    .get("answerFileId");
const answerFileIds = pageParameters
    .getAll("answerFileIds")
    .map(Number)
    .filter(function (answerFileId) {
        return Number.isInteger(answerFileId) && answerFileId > 0;
    });
if (directAnswerFileId && !answerFileIds.includes(Number(directAnswerFileId))) {
    const parsedDirectAnswerFileId = Number(directAnswerFileId);
    if (Number.isInteger(parsedDirectAnswerFileId) && parsedDirectAnswerFileId > 0) {
        answerFileIds.push(parsedDirectAnswerFileId);
    }
}

let answerFiles = [];
let selectedFileIndex = -1;
let isCompleting = false;
let isSavingOrRunning = false;
const testcaseDrafts = new Map();
const dirtyAnswerFileIds = new Set();
const sourceCodes = new Map();
const argumentAnalyses = new Map();

function createEmptyTestcase() {
    return {
        args: [],
        stdin: "",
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
    showSourceCodeButton.disabled = isBusy || !file;
    runAnswerButton.disabled = isBusy || !hasDraft ||
        file.extension === "sql" || currentTestcases().length === 0;
    saveTestcasesButton.disabled = isBusy || !hasDraft ||
        (file && file.extension === "sql");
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

function createVariableMapping(file) {
    const mapping = document.createElement("section");
    mapping.className = "testcase-mapping";
    const heading = document.createElement("h5");
    heading.textContent = "入力と格納先の対応";
    mapping.appendChild(heading);

    if (file.extension === "sql") {
        const note = document.createElement("p");
        note.className = "testcase-mapping-note";
        note.textContent = "SQL課題では解析対象外です。";
        mapping.appendChild(note);
        return mapping;
    }

    const analysis = argumentAnalyses.get(file.answerFileId);
    if (!analysis) {
        const note = document.createElement("p");
        note.className = "testcase-mapping-note";
        note.textContent = "ソースコードを解析しています...";
        mapping.appendChild(note);
        return mapping;
    }

    if (analysis.status === "unknown") {
        const note = document.createElement("p");
        note.className = "testcase-mapping-note";
        note.textContent = "解析できません。" +
            (analysis.message ? " " + analysis.message : "");
        mapping.appendChild(note);
        return mapping;
    }

    const rows = [];
    (analysis.arguments || []).forEach(function (argument) {
        rows.push({
            method: "コマンドライン引数",
            position: file.extension === "java"
                ? "args[" + argument.index + "]"
                : "sys.argv[" + (argument.index + 1) + "]",
            variableName: argument.variableName || "判定できません",
            variableType: argument.variableType || "判定できません"
        });
    });
    (analysis.stdinMappings || []).forEach(function (stdin) {
        rows.push({
            method: "標準入力",
            position: stdin.position || ((stdin.index + 1) + "行目"),
            variableName: stdin.variableName || "判定できません",
            variableType: stdin.variableType || "判定できません"
        });
    });

    if (rows.length === 0) {
        const note = document.createElement("p");
        note.className = "testcase-mapping-note";
        note.textContent = "入力と変数の対応は見つかりませんでした。" +
            (analysis.message ? " " + analysis.message : "");
        mapping.appendChild(note);
        return mapping;
    }

    const table = document.createElement("table");
    table.innerHTML =
        "<thead><tr><th>入力方法</th><th>入力位置</th>" +
        "<th>格納先の変数</th><th>変数の型</th></tr></thead>";
    const tbody = document.createElement("tbody");
    rows.forEach(function (row) {
        const tr = document.createElement("tr");
        [row.method, row.position, row.variableName, row.variableType]
            .forEach(function (text) {
                const td = document.createElement("td");
                td.textContent = text;
                tr.appendChild(td);
            });
        tbody.appendChild(tr);
    });
    table.appendChild(tbody);
    mapping.appendChild(table);
    return mapping;
}

function renderTestcases(file) {
    let testcases = testcaseDrafts.get(file.answerFileId) || [];
    testcaseList.textContent = "";

    if (file.extension === "sql") {
        const message = document.createElement("p");
        message.textContent =
            "SQL課題にテストケースは不要です。完了時にSQL文を採点します。";
        testcaseList.appendChild(message);
        updateActionButtons();
        return;
    }

    if (testcases.length === 0) {
        testcases = [createEmptyTestcase()];
        testcaseDrafts.set(file.answerFileId, testcases);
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

            inputSection.className = "testcase-input-section";
            inputHeading.textContent = "入力";
            argumentGroup.className = "testcase-input-group args-group";
            argumentHeading.textContent = "コマンドライン引数（必要な場合）";
            argumentHelp.className = "testcase-help";
            argumentHelp.textContent =
                "改行で複数の引数を区切ってください。1行目がJavaの args[0] / Pythonの sys.argv[1]、2行目以降も同じ順で渡ります。";
            stdinGroup.className = "testcase-input-group stdin-group";
            stdinHeading.textContent = "標準入力";
            stdinHelp.className = "testcase-help";
            stdinHelp.textContent =
                "プログラムが読む順に入力してください。改行で複数行を指定できます。";
            inputSection.appendChild(inputHeading);

            const args = Array.isArray(testcase.args) ? testcase.args : [];
            const argumentTextarea = createTextarea(
                args.join("\n"),
                function (value) {
                    const lines = value.replace(/\r/g, "").split("\n");
                    while (lines.length > 1 && lines[lines.length - 1] === "") {
                        lines.pop();
                    }
                    testcase.args = lines.length === 1 && lines[0] === ""
                        ? []
                        : lines;
                },
                "引数1\n引数2\n引数3"
            );
            argumentTextarea.rows = 4;
            argumentGroup.appendChild(argumentHeading);
            argumentGroup.appendChild(argumentHelp);
            argumentGroup.appendChild(createField(
                "改行区切りの引数",
                argumentTextarea
            ));

            stdinGroup.appendChild(stdinHeading);
            stdinGroup.appendChild(stdinHelp);
            stdinGroup.appendChild(createField(
                "標準入力（複数行可）",
                createTextarea(
                    testcase.stdin,
                    function (value) {
                        testcase.stdin = value;
                    },
                    "例:\nこんにちは\n9\n3"
                )
            ));
            inputSection.appendChild(stdinGroup);
            inputSection.appendChild(argumentGroup);
            inputSection.appendChild(createVariableMapping(file));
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
        if (tempId) {
            url.searchParams.set("tempId", tempId);
        }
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
        if (typeof result.answerFile.sourceCode === "string") {
            sourceCodes.set(fileId, result.answerFile.sourceCode);
        }
        if (result.answerFile.argumentAnalysis) {
            argumentAnalyses.set(fileId, result.answerFile.argumentAnalysis);
        }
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

    selectFile(0, false);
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
        testcases: mapTestcasesToRequest(file, currentTestcases()),
        tempId: tempId
    };
}

function mapTestcasesToRequest(file, testcases) {
    return testcases.map(function (testcase) {
        return {
            args: file.extension === "sql" ? [] : testcase.args,
            stdin: file.extension === "sql"
                ? testcase.stdin
                : (testcase.stdin || ""),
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
        if (tempId) {
            url.searchParams.set("tempId", tempId);
        }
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
        if (typeof result.answerFile.sourceCode === "string") {
            sourceCodes.set(file.answerFileId, result.answerFile.sourceCode);
        }
        if (result.answerFile.argumentAnalysis) {
            argumentAnalyses.set(
                file.answerFileId,
                result.answerFile.argumentAnalysis
            );
        }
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
            }),
            tempId: tempId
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

showSourceCodeButton.addEventListener("click", function () {
    if (selectedFileIndex < 0) {
        return;
    }
    const file = answerFiles[selectedFileIndex];
    const sourceCode = sourceCodes.get(file.answerFileId);
    if (typeof sourceCode !== "string") {
        resultMessage.textContent =
            "ソースコードを読み込めませんでした。ファイルを再選択してください。";
        return;
    }
    sourceCodeLanguage.textContent =
        file.extension.toUpperCase() + " / " + file.fileName;
    sourceCodeContent.textContent = sourceCode;
    if (typeof sourceCodeDialog.showModal === "function") {
        sourceCodeDialog.showModal();
    } else {
        sourceCodeDialog.setAttribute("open", "");
    }
});

closeSourceCodeButton.addEventListener("click", function () {
    sourceCodeDialog.close();
});

async function loadFiles() {
    if (!tempId && answerFileIds.length === 0) {
        uploadInfo.textContent = "課題登録情報が指定されていません。";
        resultMessage.textContent =
            "課題設定画面から課題を登録してください。";
        renderAnswerFiles([]);
        return;
    }

    uploadInfo.textContent = "登録した模範解答ファイルを取得しています...";
    try {
        const url = new URL(FILE_LIST_URL);
        if (tempId) {
            url.searchParams.set("tempId", tempId);
        } else {
            answerFileIds.forEach(function (answerFileId) {
                url.searchParams.append("answerFileIds", answerFileId);
            });
        }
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
