
"use strict";

const FILE_LIST_URL = "http://localhost:8080/Setting/files";

const uploadInfo = document.getElementById("uploadInfo");
const answerFileTable = document.getElementById("answerFileTable");
const answerFileTableBody = document.getElementById("answerFileTableBody");
const selectedFile = document.getElementById("selectedFile");
const testcaseList = document.getElementById("testcaseList");
const resultMessage = document.getElementById("resultMessage");

const tempId = new URLSearchParams(window.location.search).get("tempId");

let answerFiles = [];
let selectedFileIndex = -1;
const testcaseDrafts = new Map();

function normalizeAnswerFiles(files) {
    if (!Array.isArray(files)) {
        throw new Error("模範解答ファイル一覧の形式が正しくありません。");
    }

    return files.map(function (file) {
        if (!file || typeof file.fileName !== "string") {
            throw new Error("ファイル名を取得できませんでした。");
        }

        const fileName = file.fileName;
        const extension = fileName.split(".").pop().toLowerCase();
        const relativePath = typeof file.relativePath === "string"
            ? file.relativePath.replace(/\\/g, "/")
            : "";
        const pathParts = relativePath.split("/");

        if (
            fileName.includes("/") ||
            fileName.includes("\\") ||
            !relativePath ||
            relativePath.startsWith("/") ||
            pathParts.some(function (part) {
                return !part || part === "." || part === "..";
            }) ||
            pathParts[pathParts.length - 1] !== fileName ||
            !/^.+_ans\.(java|py|sql)$/i.test(fileName)
        ) {
            throw new Error("不正な模範解答ファイル情報が含まれています。");
        }

        return {
            fileName: fileName,
            extension: extension,
            key: relativePath,
            argumentAnalysis: normalizeArgumentAnalysis(file.argumentAnalysis, extension)
        };
    });
}

function normalizeArgumentAnalysis(analysis, extension) {
    if (!analysis || typeof analysis.status !== "string") {
        return {
            status: "unknown",
            required: false,
            count: 0,
            arguments: [],
            message: "引数の解析結果を取得できませんでした。"
        };
    }

    if (extension === "sql") {
        return {
            status: "not_applicable",
            required: false,
            count: 0,
            arguments: [],
            message: analysis.message || "SQLファイルにはコマンドライン引数はありません。"
        };
    }

    if (
        analysis.status !== "required" &&
        analysis.status !== "not_required" &&
        analysis.status !== "unknown"
    ) {
        throw new Error("コマンドライン引数の解析結果が不正です。");
    }

    if (
        analysis.status === "required" &&
        (!Number.isInteger(analysis.count) ||
            analysis.count < 1 ||
            analysis.count > 100 ||
            !Array.isArray(analysis.arguments) ||
            analysis.arguments.length !== analysis.count)
    ) {
        throw new Error("必要な引数の数を正しく取得できませんでした。");
    }

    return {
        status: analysis.status,
        required: analysis.status === "required",
        count: analysis.status === "required" ? analysis.count : 0,
        arguments: analysis.status === "required"
            ? analysis.arguments
            : [],
        message: typeof analysis.message === "string"
            ? analysis.message
            : ""
    };
}

function createEmptyTestcase() {
    return {
        args: [],
        stdin: "",
        sqlSetup: "",
        isPublic: true
    };
}

function getTestcases(file) {
    if (!testcaseDrafts.has(file.key)) {
        testcaseDrafts.set(file.key, [createEmptyTestcase()]);
    }

    return testcaseDrafts.get(file.key);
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
    textarea.value = value;

    if (placeholder) {
        textarea.placeholder = placeholder;
    }

    textarea.addEventListener("input", function () {
        onInput(textarea.value);
    });

    return textarea;
}

function renderTestcases(file) {
    const testcases = getTestcases(file);
    testcaseList.textContent = "";

    if (file.argumentAnalysis.status === "required") {
        const analysisMessage = document.createElement("p");
        analysisMessage.textContent =
            "ソースを解析した結果、コマンドライン引数が " +
            file.argumentAnalysis.count + " 個必要です。各欄に1個ずつ入力してください。";
        testcaseList.appendChild(analysisMessage);

        const mappingList = document.createElement("ul");
        file.argumentAnalysis.arguments.forEach(function (argument) {
            const mapping = document.createElement("li");
            mapping.textContent = "引数 " + (argument.index + 1) +
                "（args[" + argument.index + "]） → " +
                (argument.variableName
                    ? "変数 " + argument.variableName
                    : "ソース上の参照箇所（代入変数を特定できません）");
            mappingList.appendChild(mapping);
        });
        testcaseList.appendChild(mappingList);
    } else if (file.argumentAnalysis.status === "unknown") {
        const analysisWarning = document.createElement("p");
        analysisWarning.setAttribute("role", "alert");
        analysisWarning.textContent =
            "引数の要否をソースから確定できません。模範解答の書き方を確認してください。 " +
            file.argumentAnalysis.message;
        testcaseList.appendChild(analysisWarning);
    } else if (
        file.argumentAnalysis.status === "not_required" &&
        file.extension !== "sql"
    ) {
        const noArgumentsMessage = document.createElement("p");
        noArgumentsMessage.textContent =
            "ソース上でコマンドライン引数の参照が見つからないため、引数入力欄は表示しません。";
        testcaseList.appendChild(noArgumentsMessage);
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
            const sqlSetup = createTextarea(
                testcase.sqlSetup,
                function (value) {
                    testcase.sqlSetup = value;
                },
                "例: テスト用レコードを作成するSQL"
            );

            fields.appendChild(
                createField("テスト用データ（初期化SQL）", sqlSetup)
            );
        } else {
            if (file.argumentAnalysis.status === "required") {
                file.argumentAnalysis.arguments.forEach(function (argument) {
                    const argumentInput = document.createElement("input");
                    argumentInput.type = "text";
                    argumentInput.value = testcase.args[argument.index] || "";
                    argumentInput.placeholder =
                        "引数 " + (argument.index + 1) + " の値";
                    argumentInput.addEventListener("input", function () {
                        testcase.args[argument.index] = argumentInput.value;
                    });

                    const variableLabel = argument.variableName
                        ? "変数 " + argument.variableName
                        : "代入先を特定できない引数";

                    fields.appendChild(createField(
                        "コマンドライン引数 " + (argument.index + 1) +
                            "（args[" + argument.index + "] → " + variableLabel + "）",
                        argumentInput
                    ));
                });
            }

            const stdin = createTextarea(
                testcase.stdin,
                function (value) {
                    testcase.stdin = value;
                },
                "標準入力として渡す内容"
            );

            fields.appendChild(createField("標準入力", stdin));
        }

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
        removeButton.disabled = testcases.length === 1;
        removeButton.addEventListener("click", function () {
            testcases.splice(index, 1);
            renderTestcases(file);
        });
        actions.appendChild(removeButton);

        editor.appendChild(heading);
        editor.appendChild(fields);
        editor.appendChild(visibilityLabel);
        editor.appendChild(actions);
        testcaseList.appendChild(editor);
    });

    const addButton = document.createElement("button");
    addButton.type = "button";
    addButton.className = "testcase-list-actions";
    addButton.textContent = "テストケースを追加";
    addButton.disabled = testcases.length >= 5;
    addButton.addEventListener("click", function () {
        if (testcases.length < 5) {
            testcases.push(createEmptyTestcase());
            renderTestcases(file);
        }
    });
    testcaseList.appendChild(addButton);
}

function selectFile(index, moveFocus) {
    if (index < 0 || index >= answerFiles.length) {
        return;
    }

    selectedFileIndex = index;

    const rows = answerFileTableBody.querySelectorAll(".answer-file-row");
    const buttons = answerFileTableBody.querySelectorAll(".answer-file-button");

    rows.forEach(function (row, rowIndex) {
        const isSelected = rowIndex === selectedFileIndex;
        row.classList.toggle("is-selected", isSelected);
        buttons[rowIndex].setAttribute("aria-pressed", String(isSelected));
    });

    selectedFile.textContent = answerFiles[index].fileName;
    renderTestcases(answerFiles[index]);
    resultMessage.textContent = "模範解答ファイルを選択しました。";

    if (moveFocus) {
        buttons[index].focus();
    }
}

function renderAnswerFiles(files) {
    answerFiles = files;
    selectedFileIndex = -1;
    answerFileTableBody.textContent = "";

    if (answerFiles.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 2;
        cell.textContent = "模範解答ファイルがありません。";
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
        fileButton.textContent = file.fileName;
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

answerFileTable.addEventListener("keydown", function (event) {
    if (
        (event.key !== "ArrowUp" && event.key !== "ArrowDown") ||
        answerFiles.length === 0
    ) {
        return;
    }

    event.preventDefault();

    let nextIndex;
    if (selectedFileIndex === -1) {
        nextIndex = event.key === "ArrowDown" ? 0 : answerFiles.length - 1;
    } else {
        const direction = event.key === "ArrowDown" ? 1 : -1;
        nextIndex = Math.max(
            0,
            Math.min(answerFiles.length - 1, selectedFileIndex + direction)
        );
    }

    selectFile(nextIndex, true);
});

async function loadFiles() {
    if (!tempId) {
        uploadInfo.textContent = "アップロード情報が指定されていません。";
        resultMessage.textContent =
            "課題設定画面から模範解答ファイルをアップロードしてください。";
        renderAnswerFiles([]);
        return;
    }

    uploadInfo.textContent = "アップロード情報を取得しています...";

    try {
        const url = new URL(FILE_LIST_URL);
        url.searchParams.set("tempId", tempId);

        const response = await fetch(url);
        const result = await response.json();

        if (!response.ok || !result.success) {
            throw new Error(
                result.message || "模範解答ファイル一覧を取得できませんでした。"
            );
        }

        const files = normalizeAnswerFiles(result.files);

        uploadInfo.textContent =
            "一時保存ID: " + result.tempId +
            " / 模範解答ファイル: " + files.length + "件";

        renderAnswerFiles(files);

        resultMessage.textContent = files.length > 0
            ? "模範解答ファイルを選択してください。"
            : "アップロードされた模範解答ファイルが見つかりません。";

    } catch (error) {
        console.error(error);
        uploadInfo.textContent = "アップロード情報を取得できませんでした。";
        resultMessage.textContent =
            error.message || "通信中にエラーが発生しました。";
        renderAnswerFiles([]);
    }
}

loadFiles();
