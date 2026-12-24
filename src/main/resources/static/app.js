const $ = selector => document.querySelector(selector);
const selected = new Set();
let busy = false;

function element(tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    return node;
}

async function api(path, options = {}) {
    const token = sessionStorage.getItem('token');
    if (token) options.headers = { ...options.headers, Authorization: 'Bearer ' + token };
    const response = await fetch('/api/' + path, options);
    if (response.status === 401 && token) {
        signOut();
        throw Error('Session expired.');
    }
    if (response.status === 204) return;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw Error(data.message || 'Request failed. Check the file size.');
    return data;
}

function updateControls() {
    $('#selection').textContent = selected.size
        ? 'Searching ' + selected.size + (selected.size === 1 ? ' document' : ' documents')
        : 'Add or select notes to start. You can also try the sample.';
    $('main').querySelectorAll('button, input, textarea').forEach(node => node.disabled = busy);
    for (const id of ['#ask', '#quiz', '#cards']) $(id).disabled = busy || !selected.size;
}

async function run(action) {
    if (busy) return;
    busy = true;
    $('#notice').textContent = '';
    $('#result').replaceChildren();
    updateControls();
    try {
        await action();
    } catch (error) {
        $('#notice').textContent = error.message;
    } finally {
        busy = false;
        updateControls();
    }
}

async function refresh(initial = false) {
    const docs = await api('documents');
    const list = $('#documents');
    list.replaceChildren();
    $('#count').textContent = docs.length;
    for (const id of selected) if (!docs.some(doc => doc.id === id)) selected.delete(id);
    for (const doc of docs) {
        if (initial) selected.add(doc.id);
        const row = element('div', '');
        row.className = 'row';
        const checkbox = document.createElement('input');
        checkbox.type = 'checkbox';
        checkbox.checked = selected.has(doc.id);
        checkbox.onchange = () => {
            if (checkbox.checked) selected.add(doc.id);
            else selected.delete(doc.id);
            $('#result').replaceChildren();
            updateControls();
        };
        const label = element('label', '');
        label.append(checkbox, doc.name);
        const remove = element('button', '×');
        remove.setAttribute('aria-label', 'Remove ' + doc.name);
        remove.onclick = () => {
            if (confirm('Remove ' + doc.name + ' from your library? Saved answers retain excerpts until you clear history.')) {
                run(async () => {
                    await api('documents/' + doc.id, { method: 'DELETE' });
                    await refresh();
                });
            }
        };
        row.append(label, remove);
        list.append(row);
    }
}

async function upload(files) {
    const errors = [];
    for (const file of files) {
        $('#notice').textContent = 'Reading ' + file.name + '…';
        const data = new FormData();
        data.append('file', file);
        try {
            const doc = await api('documents', { method: 'POST', body: data });
            selected.add(doc.id);
        } catch (error) {
            errors.push(file.name + ' — ' + error.message);
        }
    }
    $('#notice').textContent = errors.join(' ');
    await refresh();
}

$('#upload').onclick = () => $('#files').click();
$('#files').onchange = event => {
    const files = Array.from(event.target.files);
    event.target.value = '';
    run(() => upload(files));
};

$('#sample').onclick = () => run(async () => {
    const response = await fetch('/sample.txt');
    if (!response.ok) throw Error('Sample unavailable.');
    const sample = new File([await response.blob()], 'Operating systems.txt', { type: 'text/plain' });
    await upload([sample]);
    $('textarea').value = 'What are the four conditions for deadlock?';
});

$('textarea').onkeydown = event => {
    if (event.ctrlKey && event.key === 'Enter' && !$('#ask').disabled) $('form').requestSubmit();
};

$('form').onsubmit = event => {
    event.preventDefault();
    run(async () => {
        $('#ask').textContent = 'Searching…';
        try {
            const result = await api('ask', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ question: $('textarea').value, ids: [...selected] })
            });
            displayAnswer(result);
        } finally {
            $('#ask').textContent = 'Ask StudyMate ↗';
        }
    });
};

function displayAnswer(result) {
    const panel = $('#result');
    panel.append(element('article', result.answer));
    if (result.sources.length) panel.append(element('h2', 'Sources'));
    result.sources.forEach((source, i) => {
        const card = document.createElement('details');
        card.open = i === 0;
        card.append(element('summary', '[' + (i+1) + '] ' + source.document + ' · Page ' + source.page),
            element('p', source.text));
        panel.append(card);
    });
}

function signOut() {
    sessionStorage.removeItem('token');
    location.reload();
}

function openWorkspace() {
    $('#welcome').hidden = true;
    $('main').hidden = false;
    run(async () => {
        const status = await api('status');
        $('#mode').textContent = status.configured ? 'Gemini configured' : 'Local search';
        await refresh(true);
    });
}

$('#logout').onclick = signOut;
$('#auth').onsubmit = async event => {
    event.preventDefault();
    const action = event.submitter?.value || 'login';
    const fields = Object.fromEntries(new FormData(event.target));
    $('#authError').textContent = '';
    try {
        const session = await api('auth/' + action, {
            method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(fields)
        });
        sessionStorage.setItem('token', session.token);
        event.target.reset();
        openWorkspace();
    } catch (error) {
        $('#authError').textContent = error.message;
    }
};

if (sessionStorage.getItem('token')) openWorkspace();


// Free Render instances lose their local library when they restart.
if (location.hostname.endsWith('.onrender.com')) {
    const notice = element('p', 'Temporary demo. Use sample notes and a unique password. Accounts, notes and history can disappear on restart.');
    notice.style.cssText = 'background:#fef3cb;text-align:center;margin:0;padding:12px';
    $('header').after(notice);
    $('#files + small').textContent = 'PDF or TXT · 2 MB per file';
}
