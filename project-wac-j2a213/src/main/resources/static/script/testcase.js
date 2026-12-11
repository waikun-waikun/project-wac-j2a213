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
            key: relativePath
        };
    });
}

function createEmptyTestcase() {
    return {
        args: "",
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
            const args = document.createElement("input");
            args.type = "text";
            args.value = testcase.args;
            args.placeholder = "例: 10 20";
            args.addEventListener("input", function () {
                testcase.args = args.value;
            });

            const stdin = createTextarea(
                testcase.stdin,
                function (value) {
                    testcase.stdin = value;
                },
                "標準入力として渡す内容"
            );

            fields.appendChild(createField("コマンドライン引数", args));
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
        uploadInfo.textContent = "一時保存IDが指定されていません。";
        resultMessage.textContent =
            "Setting画面から模範解答ファイルをアップロードしてください。";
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
