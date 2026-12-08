const api = '/api/exercises';
const categories = ['TECHNICAL', 'TACTICAL', 'PHYSICAL', 'RECOVERY'];
const intensities = ['LOW', 'MEDIUM', 'HIGH'];

const element = id => document.getElementById(id);
const exerciseForm = element('exercise-form');
const importForm = element('import-form');
const diagramForm = element('diagram-form');
const deleteForm = element('delete-form');
const categoryFilter = element('category-filter');
const preview = element('diagram-preview');
let exercises = [];
let libraryLoaded = false;
let selectedId;
let previewUrl;

class ApiError extends Error {
  constructor(status, problem) {
    super(problem?.detail || (status === 413 ? 'The file is too large.' : `Request failed (${status}).`));
    this.status = status;
    this.fields = problem?.errors ?? {};
  }
}

async function request(path, options) {
  const response = await fetch(api + path, options);
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    throw new ApiError(response.status, problem);
  }
  return response;
}

function humanize(value) {
  return value.charAt(0) + value.slice(1).toLowerCase();
}

function addOptions(select, values) {
  for (const value of values) {
    select.add(new Option(humanize(value), value));
  }
}

function message(target, text, isError = false) {
  target.textContent = text;
  target.classList.toggle('error', isError);
  target.hidden = !text;
}

function formMessage(form, text, isError) {
  message(form.querySelector('.form-message'), text, isError);
}

function showError(form, error) {
  formMessage(form, error instanceof ApiError ? error.message : 'Something went wrong. Please try again.', true);
  let firstInvalid;
  for (const hint of form.querySelectorAll('[data-error]')) {
    const name = hint.dataset.error;
    if (!error.fields?.[name]) continue;
    hint.textContent = error.fields[name];
    const input = form.elements.namedItem(name);
    input.setAttribute('aria-invalid', 'true');
    firstInvalid ??= input;
  }
  firstInvalid?.focus();
}

function clearErrors(form) {
  formMessage(form, '');
  for (const hint of form.querySelectorAll('[data-error]')) {
    hint.textContent = '';
    form.elements.namedItem(hint.dataset.error).removeAttribute('aria-invalid');
  }
}

function open(form) {
  form.reset();
  clearErrors(form);
  form.closest('dialog').showModal();
}

async function perform(form, action) {
  if (form.dataset.busy) return;
  form.dataset.busy = 'true';
  const buttons = [...form.querySelectorAll('button')];
  buttons.forEach(button => { button.disabled = true; });
  try {
    await action();
  } catch (error) {
    showError(form, error);
  } finally {
    buttons.forEach(button => { button.disabled = false; });
    delete form.dataset.busy;
  }
}

function textNode(tag, text, className) {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) node.className = className;
  return node;
}

function rowButton(label, exercise, handler, className) {
  const button = textNode('button', label, className);
  button.type = 'button';
  button.setAttribute('aria-label', `${label}: ${exercise.name}`);
  button.addEventListener('click', () => handler(exercise));
  return button;
}

function exerciseRow(exercise) {
  const row = document.createElement('li');
  const summary = document.createElement('div');
  const metadata = document.createElement('div');
  metadata.className = 'metadata';
  metadata.append(
    textNode('strong', humanize(exercise.category), 'category'),
    textNode('span', `${exercise.recommendedDurationMinutes} min`),
    textNode('span', `${humanize(exercise.intensity)} intensity`)
  );
  summary.append(textNode('h2', exercise.name),
    textNode('p', exercise.description, 'exercise-description'), metadata);
  const actions = document.createElement('div');
  actions.className = 'actions';
  actions.append(rowButton('Diagram', exercise, openDiagram),
    rowButton('Edit', exercise, openExercise),
    rowButton('Delete', exercise, openDelete, 'danger'));
  row.append(summary, actions);
  return row;
}

function render() {
  if (!libraryLoaded) return;
  const query = element('search').value.trim().toLowerCase();
  const category = categoryFilter.value;
  const matching = exercises.filter(exercise =>
    (!category || category === exercise.category)
    && (exercise.name.toLowerCase().includes(query) || exercise.description.toLowerCase().includes(query)));
  element('count').textContent = `${matching.length} of ${exercises.length} exercises`;
  element('exercises').replaceChildren(...matching.map(exerciseRow));
  const empty = exercises.length === 0 ? 'Your library is empty. Add an exercise or import a CSV.'
    : 'No exercises match these filters.';
  message(element('library-state'), matching.length ? '' : empty);
}

async function loadExercises() {
  try {
    exercises = await (await request('')).json();
    libraryLoaded = true;
    render();
  } catch {
    const text = 'Could not load the exercise library. Refresh the page to try again.';
    message(element(libraryLoaded ? 'page-notice' : 'library-state'), text, true);
  }
}

function openExercise(exercise) {
  selectedId = exercise?.id;
  element('exercise-title').textContent = exercise ? 'Edit exercise' : 'Add exercise';
  open(exerciseForm);
  if (exercise) {
    for (const input of exerciseForm.querySelectorAll('[name]')) {
      input.value = exercise[input.name];
    }
  }
}

function openDelete(exercise) {
  selectedId = exercise.id;
  element('delete-copy').textContent = `“${exercise.name}” will be removed from the library.`;
  open(deleteForm);
}

function clearPreview() {
  if (previewUrl) URL.revokeObjectURL(previewUrl);
  previewUrl = undefined;
  preview.removeAttribute('src');
  preview.hidden = true;
}

async function loadDiagram(id) {
  const state = element('diagram-state');
  const remove = element('remove-diagram');
  clearPreview();
  remove.hidden = true;
  state.textContent = 'Loading diagram…';
  try {
    const image = await (await request(`/${id}/diagram`)).blob();
    previewUrl = URL.createObjectURL(image);
    preview.src = previewUrl;
    preview.hidden = false;
    remove.hidden = false;
    state.textContent = '';
  } catch (error) {
    state.textContent = error.status === 404 ? 'No diagram attached.' : 'Could not load this diagram.';
  }
}

function openDiagram(exercise) {
  selectedId = exercise.id;
  element('diagram-exercise').textContent = exercise.name;
  preview.alt = `Diagram for ${exercise.name}`;
  open(diagramForm);
  return perform(diagramForm, () => loadDiagram(exercise.id));
}

exerciseForm.addEventListener('submit', event => {
  event.preventDefault();
  clearErrors(exerciseForm);
  const formData = new FormData(exerciseForm);
  const payload = Object.fromEntries(formData);
  payload.name = payload.name.trim();
  payload.description = payload.description.trim();
  payload.recommendedDurationMinutes = Number(payload.recommendedDurationMinutes);
  const isEdit = selectedId !== undefined;
  void perform(exerciseForm, async () => {
    await request(isEdit ? `/${selectedId}` : '', {
      method: isEdit ? 'PUT' : 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    exerciseForm.closest('dialog').close();
    message(element('page-notice'), isEdit ? 'Exercise updated.' : 'Exercise added.');
    await loadExercises();
  });
});

deleteForm.addEventListener('submit', event => {
  event.preventDefault();
  void perform(deleteForm, async () => {
    await request(`/${selectedId}`, { method: 'DELETE' });
    deleteForm.closest('dialog').close();
    message(element('page-notice'), 'Exercise deleted.');
    await loadExercises();
  });
});

importForm.addEventListener('submit', event => {
  event.preventDefault();
  const errors = element('import-errors');
  errors.replaceChildren();
  errors.hidden = true;
  formMessage(importForm, '');
  const file = new FormData(importForm);
  void perform(importForm, async () => {
    const result = await (await request('/import', { method: 'POST', body: file })).json();
    formMessage(importForm, `Imported ${result.importedCount}. Skipped ${result.errors.length}.`);
    for (const error of result.errors) {
      errors.append(textNode('li', `Row ${error.row}: ${error.messages.join('. ')}`));
    }
    errors.hidden = result.errors.length === 0;
    importForm.reset();
    await loadExercises();
  });
});

diagramForm.addEventListener('submit', event => {
  event.preventDefault();
  formMessage(diagramForm, '');
  const file = new FormData(diagramForm);
  void perform(diagramForm, async () => {
    await request(`/${selectedId}/diagram`, { method: 'PUT', body: file });
    diagramForm.reset();
    await loadDiagram(selectedId);
    formMessage(diagramForm, 'Diagram saved.');
  });
});

element('remove-diagram').addEventListener('click', () => {
  formMessage(diagramForm, '');
  void perform(diagramForm, async () => {
    await request(`/${selectedId}/diagram`, { method: 'DELETE' });
    await loadDiagram(selectedId);
    formMessage(diagramForm, 'Diagram removed.');
  });
});

for (const dialog of document.querySelectorAll('dialog')) {
  const form = dialog.querySelector('form');
  dialog.addEventListener('cancel', event => {
    if (form.dataset.busy) event.preventDefault();
  });
  form.querySelector('[data-close]').addEventListener('click', () => dialog.close());
}
element('diagram-dialog').addEventListener('close', clearPreview);
element('open-create').addEventListener('click', () => openExercise());
element('open-import').addEventListener('click', () => {
  element('import-errors').replaceChildren();
  element('import-errors').hidden = true;
  open(importForm);
});
element('search').addEventListener('input', render);
categoryFilter.addEventListener('change', render);
addOptions(categoryFilter, categories);
addOptions(exerciseForm.elements.namedItem('category'), categories);
addOptions(exerciseForm.elements.namedItem('intensity'), intensities);
void loadExercises();
