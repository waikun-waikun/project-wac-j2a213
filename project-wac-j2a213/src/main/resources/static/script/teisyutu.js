var UPLOAD_URL = 'http://localhost:8080/upload';
var ALLOWED_EXTENSIONS = ['sql', 'java', 'py'];
var MAX_SIZE = 100 * 1024; // 100KBを上限にする
var TOAST_DURATION_MS = 10000;

var STATUS_LABEL = {
    waiting: '待機',
    uploading: '送信中',
    done: '内容確認へ',
    error: 'エラー'
};

var dropZone      = document.getElementById('dropZone');
var fileInput     = document.getElementById('fileInput');
var listHeader    = document.getElementById('listHeader');
var uploadSummary = document.getElementById('uploadSummary');
var fileList      = document.getElementById('fileList');
var uploadActions = document.getElementById('uploadActions');
var startBtn      = document.getElementById('startBtn');
var toastEl       = document.getElementById('toast');

var fileItems = [];
var dragDepth = 0;

dropZone.addEventListener('dragover', function (e) {
    e.preventDefault();
});

dropZone.addEventListener('dragenter', function (e) {
    e.preventDefault();
    dragDepth++;
    dropZone.classList.add('is-dragover');
});

dropZone.addEventListener('dragleave', function () {
    dragDepth--;
    if (dragDepth === 0) {
        dropZone.classList.remove('is-dragover');
    }
});

dropZone.addEventListener('drop', function (e) {
    e.preventDefault();
    dragDepth = 0;
    dropZone.classList.remove('is-dragover');
    addFiles(e.dataTransfer.files);
});

fileInput.addEventListener('change', function () {
    addFiles(fileInput.files);
    fileInput.value = '';
});

dropZone.addEventListener('click', function (e) {
    if (e.target.closest('button,a,label,input')) {
        return;
    }
    fileInput.click();
});

function addFiles(files) {
    Array.prototype.forEach.call(files, function (file) {
        var isDuplicate = fileItems.some(function (item) {
            return item.file.name === file.name;
        });
        if (isDuplicate) {
            showToast('同じ名前のファイルが追加済みです');
            return;
        }

        var errorMessage = validate(file);
        fileItems.push({
            file: file,
            status: errorMessage ? 'error' : 'waiting',
            errorMessage: errorMessage
        });
    });
    render();
}

function validate(file) {
    if (ALLOWED_EXTENSIONS.indexOf(getExtension(file.name)) === -1) {
        return '対応していない形式です';
    }
    if (file.size > MAX_SIZE) {
        return '100KBを超えています';
    }
    return '';
}

startBtn.addEventListener('click', function () {
    uploadNext();
});

var hasUploadedInBatch = false;

function uploadNext() {
    var item = null;
    for (var i = 0; i < fileItems.length; i++) {
        if (fileItems[i].status === 'waiting') {
            item = fileItems[i];
            break;
        }
    }

    if (!item) {
        if (hasUploadedInBatch) {
            var errorCount = fileItems.filter(function (f) {
                return f.status === 'error';
            }).length;

            if (errorCount > 0) {
                showToast('送信に失敗したファイルがあります (エラー ' + errorCount + '件）');
            } else {
                showToast('すべての送信が完了しました');
            }
            hasUploadedInBatch = false;
        }
        render();
        return;
    }
    hasUploadedInBatch = true;
    item.status = 'uploading';
    render();

    var formData = new FormData();
    formData.append('uploadFile', item.file);

    fetch(UPLOAD_URL, {
        method: 'POST',
        body: formData
    })
        .then(function (res) {
            if (!res.ok) {
                throw new Error('HTTP ' + res.status);
            }
            return res.text();
        })
        .then(function (text) {
            if (text === 'success') {
                item.status = 'done';
            } else {
                item.status = 'error';
                item.errorMessage = text;
            }
            render();
            uploadNext();
        })
        .catch(function () {
            item.status = 'error';
            item.errorMessage = '送信に失敗しました';
            render();
            uploadNext();
        });
}

function render() {
    var isUploading = fileItems.some(function (item) { return item.status === 'uploading'; });
    var doneCount = 0;
    var waitingCount = 0;

    fileItems.forEach(function (item) {
        if (item.status === 'done') { doneCount++; }
        if (item.status === 'waiting') { waitingCount++; }
    });

    var hasFiles = fileItems.length > 0;
    listHeader.hidden = !hasFiles;
    // uploadActions.hidden = !hasFiles;

    uploadSummary.textContent = fileItems.length + '件中 ' + doneCount + '件完了';

    startBtn.disabled = isUploading || waitingCount === 0;

    fileList.textContent = '';
    fileItems.forEach(function (item) {
        fileList.appendChild(createFileItem(item, isUploading));
    });
}

function createFileItem(item, isUploading) {
    var li = document.createElement('li');
    li.className = 'file-item';
    if (item.status === 'error') {
        li.classList.add('is-error');
    }

    var row = document.createElement('div');
    row.className = 'file-row';

    var name = document.createElement('span');
    name.className = 'file-name';
    name.textContent = item.file.name;
    name.title = item.file.name;

    var size = document.createElement('span');
    size.className = 'file-size';
    size.textContent = formatSize(item.file.size);

    var status = document.createElement('span');
    status.className = 'file-status';

    if (item.status === 'done') {
        // <form method="post" action="/sub_result"> を作成
        var form = document.createElement('form');
        form.method = 'post';
        form.action = '/sub_result';

        // <button type="submit" class="modal-btn">内容確認へ</button> を作成
        var confirmBtn = document.createElement('button');
        confirmBtn.type = 'submit';
        confirmBtn.className = 'modal-btn';
        confirmBtn.textContent = STATUS_LABEL[item.status]; // '内容確認へ'

        // フォーム送信時に sessionStorage へ保存
        form.addEventListener('submit', function () {
            var ext = getExtension(item.file.name);
            var kamoku = (ext === 'java') ? 'Java' : (ext === 'py') ? 'Python' : 'SQL';

            // ファイル名に practice が含まれていれば _Practice、なければ _task にする
            var isPractice = /practice/i.test(item.file.name);
            var typePrefix = isPractice ? '_Practice' : '_task';

            var numMatch = item.file.name.match(/\d+/);
            var kadaiNo = numMatch ? numMatch[0] : '1';
            var taskNo = kamoku + typePrefix + kadaiNo;

            // body の data属性（または hidden要素）から取得
            var yearNo = document.body.dataset.nendo || '2026';
            var classNo = document.body.dataset.classId || 'J2A1';
            var studentNo = document.body.dataset.syusseki || '1';

            sessionStorage.setItem('active4Data', yearNo);
            sessionStorage.setItem('active3Data', classNo);
            sessionStorage.setItem('studentNumberData', studentNo);
            sessionStorage.setItem('active2Data', taskNo);
        });

        form.appendChild(confirmBtn);
        status.appendChild(form);
    } else {
        status.textContent = STATUS_LABEL[item.status];
    }

    var removeBtn = document.createElement('button');
    removeBtn.type = 'button';
    removeBtn.className = 'file-remove';
    removeBtn.setAttribute('aria-label', item.file.name + ' を削除');
    removeBtn.textContent = '×';
    removeBtn.disabled = isUploading;
    removeBtn.addEventListener('click', function () {
        var idx = fileItems.indexOf(item);
        if (idx !== -1) {
            fileItems.splice(idx, 1);
            render();
        }
    });

    row.appendChild(name);
    row.appendChild(size);
    row.appendChild(status);
    row.appendChild(removeBtn);
    li.appendChild(row);

    if (item.status === 'error' && item.errorMessage) {
        var errorText = document.createElement('p');
        errorText.className = 'file-error-text';
        errorText.textContent = item.errorMessage;
        li.appendChild(errorText);
    }

    return li;
}

function getExtension(fileName) {
    return fileName.split('.').pop().toLowerCase();
}

function formatSize(bytes) {
    if (bytes < 1024 * 1024) {
        return Math.max(1, Math.round(bytes / 1024)) + 'KB';
    }
    return (bytes / 1024 / 1024).toFixed(1) + 'MB';
}

var toastTimerId = null;

function showToast(message) {
    toastEl.textContent = message;
    toastEl.hidden = false;
    if (toastTimerId) { clearTimeout(toastTimerId); }
    toastTimerId = setTimeout(function () {
        toastEl.hidden = true;
        toastTimerId = null;
    }, TOAST_DURATION_MS);
}
