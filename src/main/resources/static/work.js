/* Экран работы: шаги, декомпозиция из библиотеки, прогресс.
   Таймер добавляется в следующем блоке — панель уже в разметке. */

const $ = (id) => document.getElementById(id);

const STATUS_LABEL = {
  NEW: 'новая',
  IN_PROGRESS: 'в работе',
  ALMOST_DONE: 'почти готово',
  DONE: 'сдано'
};

const DIFFICULTY = {EASY: 'лёгкая', MEDIUM: 'средняя', HARD: 'сложная'};

const state = {
  workId: Number(new URLSearchParams(location.search).get('id')),
  work: null,
  steps: [],
  selectedId: null
};

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, ch => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[ch]);
}

function plural(n, one, few, many) {
  const mod10 = n % 10, mod100 = n % 100;
  if (mod10 === 1 && mod100 !== 11) return one;
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 10 || mod100 >= 20)) return few;
  return many;
}

function formatDate(iso) {
  if (!iso) return '';
  const date = new Date(iso + 'T00:00:00');
  return date.toLocaleDateString('ru-RU', {day: 'numeric', month: 'long'});
}

async function api(path, options) {
  const response = await fetch(path, options);
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error((data && data.message) || ('HTTP ' + response.status));
    error.code = data && data.code;
    error.status = response.status;
    throw error;
  }
  return data;
}

function statusChip(status) {
  const cls = status === 'DONE' ? 'chip--muted'
    : (status === 'IN_PROGRESS' || status === 'ALMOST_DONE') ? 'chip--blue' : 'chip--lime';
  return '<span class="chip ' + cls + '">' + STATUS_LABEL[status] + '</span>';
}

function renderHeader() {
  const work = state.work;
  document.title = 'Долг — ' + work.title;
  $('workTitle').textContent = work.title;
  $('workKind').textContent = work.kind ? work.kind : 'Работа';
  $('crumbSubject').textContent = work.subject;

  const meta = [];
  if (work.teacher) meta.push('<b>' + escapeHtml(work.teacher) + '</b>');
  if (work.deadline) meta.push('дедлайн <b>' + formatDate(work.deadline) + '</b>');
  meta.push('сложность <b>' + DIFFICULTY[work.difficulty || 'MEDIUM'] + '</b>');
  if (work.estimatedMinutes) meta.push('оценка <b>' + work.estimatedMinutes + ' мин</b>');
  $('workMeta').innerHTML = meta.join('<span>·</span>');

  $('statusChip').innerHTML = statusChip(work.status);
}

function renderSteps() {
  const steps = state.steps;
  const list = $('stepsList');
  const empty = $('stepsEmpty');

  const done = steps.filter(s => s.done).length;
  $('stepsCount').textContent = steps.length + ' ' + plural(steps.length, 'шаг', 'шага', 'шагов');
  $('progressLabel').textContent = done + ' из ' + steps.length + ' ' + plural(steps.length, 'шага', 'шагов', 'шагов');
  $('progressBar').style.width = (steps.length ? Math.round(done / steps.length * 100) : 0) + '%';

  const planned = steps.filter(s => !s.done).reduce((sum, s) => sum + s.minutes, 0);
  $('minutesLabel').textContent = planned ? 'осталось ' + planned + ' мин' : '';

  if (!steps.length) {
    list.innerHTML = '';
    empty.hidden = false;
    $('decomposeBtn').hidden = false;
    $('editStepsBtn').hidden = true;
    return;
  }
  empty.hidden = true;
  $('decomposeBtn').hidden = true;
  $('editStepsBtn').hidden = false;

  const selected = state.selectedId && steps.some(s => s.id === state.selectedId)
    ? state.selectedId
    : (steps.find(s => !s.done) || steps[0]).id;
  state.selectedId = selected;

  list.innerHTML = steps.map((step, index) => {
    const classes = 'step' + (step.done ? ' is-done' : '') + (step.id === selected ? ' is-selected' : '');
    return '<div class="' + classes + '" data-id="' + step.id + '">'
      + '<input type="checkbox" ' + (step.done ? 'checked' : '') + ' aria-label="Шаг выполнен">'
      + '<div><div class="step-text">' + escapeHtml(step.text) + '</div>'
      + '<div class="step-sub">шаг ' + (index + 1) + ' из ' + steps.length + '</div></div>'
      + '<span class="step-min">' + step.minutes + ' мин</span>'
      + '</div>';
  }).join('');
}

async function reload() {
  const [work, steps] = await Promise.all([
    api('/api/works/' + state.workId),
    api('/api/works/' + state.workId + '/steps')
  ]);
  state.work = work;
  state.steps = steps;
  renderHeader();
  renderSteps();
}

async function toggleStep(stepId, done) {
  $('stepsError').hidden = true;
  try {
    await api('/api/steps/' + stepId, {
      method: 'PATCH',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({done: done})
    });
    await reload();
  } catch (error) {
    showError(error.message);
    await reload().catch(() => {});
  }
}

function showError(message) {
  const box = $('stepsError');
  box.textContent = message;
  box.hidden = false;
}

/* ---------- редактор шагов ---------- */

const dialog = $('stepsDialog');
const form = $('stepsForm');
const editorList = $('editorList');
const editorError = $('stepsErrorText');

function addEditorRow(text = '', minutes = 15) {
  const row = document.createElement('div');
  row.className = 'editor-row';
  row.innerHTML = '<input class="row-text" maxlength="500" placeholder="Что сделать" value="' + escapeHtml(text) + '">'
    + '<input class="row-min" type="number" min="5" max="25" step="5" value="' + minutes + '" aria-label="Минут">'
    + '<button type="button" class="btn-ghost row-remove" aria-label="Удалить шаг">×</button>';
  row.querySelector('.row-remove').addEventListener('click', () => {
    row.remove();
    if (!editorList.children.length) addEditorRow();
  });
  editorList.appendChild(row);
}

function openEditor(steps) {
  editorError.hidden = true;
  editorList.innerHTML = '';
  if (steps.length) {
    steps.forEach(step => addEditorRow(step.text, step.minutes));
  } else {
    addEditorRow();
  }
  dialog.showModal();
  editorList.querySelector('.row-text')?.focus();
}

function collectRows() {
  return [...editorList.querySelectorAll('.editor-row')]
    .map(row => ({
      text: row.querySelector('.row-text').value.trim(),
      minutes: Number(row.querySelector('.row-min').value)
    }))
    .filter(step => step.text);
}

$('editStepsBtn').addEventListener('click', () => {
  const done = state.steps.filter(s => s.done).length;
  if (done > 0) {
    const ok = confirm('Правка списка сбросит отметки о выполненных шагах (' + done + '). Продолжить?');
    if (!ok) return;
  }
  openEditor(state.steps);
});

$('decomposeBtn').addEventListener('click', () => decompose());
$('decomposeEmptyBtn').addEventListener('click', () => decompose());

async function decompose(replace = false) {
  $('stepsError').hidden = true;
  try {
    const draft = await api('/api/works/' + state.workId + '/decompose?replace=' + replace, {method: 'POST'});
    openEditor(draft.steps);
  } catch (error) {
    if (error.status === 409) {
      const ok = confirm('У работы уже есть шаги. Заменить их предложенными?');
      if (ok) await decompose(true);
      return;
    }
    showError(error.message);
  }
}

$('editorAdd').addEventListener('click', () => addEditorRow());

$('stepsCancel').addEventListener('click', () => dialog.close());

dialog.addEventListener('click', (event) => {
  if (event.target === dialog) dialog.close();
});

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  editorError.hidden = true;

  const steps = collectRows();
  if (!steps.length) {
    editorError.textContent = 'Нужен хотя бы один шаг.';
    editorError.hidden = false;
    return;
  }
  const bad = steps.find(step => !Number.isFinite(step.minutes) || step.minutes < 5 || step.minutes > 25);
  if (bad) {
    editorError.textContent = 'Каждый шаг — от 5 до 25 минут: «' + bad.text + '».';
    editorError.hidden = false;
    return;
  }

  try {
    await api('/api/works/' + state.workId + '/steps', {
      method: 'PUT',
      headers: {'Content-Type': 'application/json'},
      body: JSON.stringify({steps: steps})
    });
    dialog.close();
    await reload();
  } catch (error) {
    editorError.textContent = error.message;
    editorError.hidden = false;
  }
});

/* ---------- отметки и выбор шага ---------- */

$('stepsList').addEventListener('click', async (event) => {
  const row = event.target.closest('.step');
  if (!row) return;
  const id = Number(row.dataset.id);
  const checkbox = event.target.matches('input[type="checkbox"]');
  if (checkbox) {
    await toggleStep(id, event.target.checked);
    return;
  }
  state.selectedId = id;
  renderSteps();
});

/* ---------- старт ---------- */

async function main() {
  if (!state.workId) {
    document.querySelector('main').innerHTML =
      '<div class="error">Не указан номер работы. <a href="/">Вернуться на дашборд</a></div>';
    return;
  }
  try {
    await reload();
    if (new URLSearchParams(location.search).has('new') && !state.steps.length) {
      await decompose();
    }
    // панель таймера включает следующий блок — пока её не показываем
    $('timerPanel').hidden = true;
  } catch (error) {
    if (error.status === 404) {
      document.querySelector('main').innerHTML =
        '<div class="error">Работа не найдена. <a href="/">Вернуться на дашборд</a></div>';
      return;
    }
    showError(error.message);
  }

  fetch('/api/profile').then(response => {
    if (response.status !== 200) return null;
    return response.json();
  }).then(profile => {
    if (!profile) return;
    $('userName').textContent = profile.name;
    $('avatar').textContent = profile.name.trim().charAt(0).toUpperCase();
    const details = [profile.groupName, profile.university].filter(Boolean).join(' · ');
    $('userGroup').textContent = details || 'профиль';
  }).catch(() => {});
}

main();
