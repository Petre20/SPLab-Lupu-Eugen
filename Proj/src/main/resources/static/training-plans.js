const element = id => document.getElementById(id);
const dialog = element('plan-dialog');
const form = element('plan-form');
const submit = element('submit-plan-action');
const cancel = element('cancel-plan-action');
const notice = element('plan-notice');
const plansPath = '/training-plans';

const types = {
  plan: { label: 'plan', path: plansPath, fields: ['name'] },
  week: { label: 'week', path: '/training-weeks', fields: ['weekNumber'] },
  session: { label: 'session', path: '/training-sessions', fields: ['name', 'scheduledAt', 'objective'] },
  block: { label: 'block', path: '/training-blocks', fields: ['name'] },
  exercise: { label: 'exercise', path: '/session-exercises', fields: ['exerciseId', 'durationMinutes'] }
};
const fields = {
  name: { label: 'Name', type: 'text', maxLength: 255 },
  weekNumber: { label: 'Week number', type: 'number' },
  scheduledAt: { label: 'Scheduled date and time', type: 'datetime-local' },
  objective: { label: 'Objective', type: 'textarea' },
  exerciseId: { label: 'Library exercise', type: 'select' },
  durationMinutes: { label: 'Duration (minutes)', type: 'number' }
};

let plans = [];
const selected = {};
let action;

class ApiError extends Error {
  constructor(response, problem) {
    super(problem?.detail || `Request failed (${response.status}).`);
    this.fields = problem?.errors ?? {};
  }
}

async function request(path, method = 'GET', body) {
  const options = { method };
  if (body !== undefined) {
    options.headers = { 'Content-Type': 'application/json' };
    options.body = JSON.stringify(body);
  }
  const response = await fetch('/api' + path, options);
  if (!response.ok) throw new ApiError(response, await response.json().catch(() => null));
  if (response.status !== 204) return response.json();
}

function node(tag, className = '', text) {
  const result = document.createElement(tag);
  if (className) result.className = className;
  if (text !== undefined) result.textContent = text;
  return result;
}

function button(label, handler, className = '', accessibleName) {
  const result = node('button', className, label);
  result.type = 'button';
  if (accessibleName) result.setAttribute('aria-label', accessibleName);
  result.addEventListener('click', handler);
  return result;
}

function actions(...buttons) {
  const group = node('div', 'actions');
  group.append(...buttons);
  return group;
}

function showMessage(target, text, error = false) {
  target.textContent = text;
  target.classList.toggle('error', error);
  target.hidden = !text;
}

function showError(target, error) {
  showMessage(target, error instanceof ApiError ? error.message : 'Something went wrong. Please try again.', true);
}

function nameOf(type, item) {
  return type === 'week' ? `Week ${item.weekNumber}` : item.name;
}

function choose(items, type) {
  const item = items.find(item => item.id === selected[type]) ?? items[0];
  selected[type] = item?.id;
  return item;
}

async function loadPlans() {
  plans = await request(plansPath);
  render();
  element('add-plan').disabled = false;
}

function select(type, id) {
  selected[type] = id;
  if (type === 'plan') selected.week = undefined;
  selected.session = undefined;
  render();
  if (type === 'plan') {
    element('plan-list').querySelector('[aria-pressed="true"]')?.focus();
  } else {
    element(type + '-selector')?.focus();
  }
}

function render() {
  const plan = choose(plans, 'plan');
  const list = element('plan-list');
  list.replaceChildren();
  plans.forEach(item => {
    const row = node('li');
    const control = button(item.name, () => select('plan', item.id));
    control.setAttribute('aria-pressed', String(item.id === plan?.id));
    row.append(control);
    list.append(row);
  });
  const state = element('plan-list-state');
  state.textContent = plans.length ? '' : 'No plans yet.';
  state.hidden = plans.length > 0;
  const detail = element('plan-detail');
  if (!plan) {
    detail.replaceChildren(node('p', 'empty', 'Add a plan to start scheduling sessions.'));
    return;
  }
  const week = choose(plan.weeks, 'week');
  const session = choose(week?.sessions ?? [], 'session');

  const heading = node('div', 'detail-section detail-heading');
  heading.append(node('h2', '', plan.name), actions(...editActions('plan', plan)));
  const selectors = node('div', 'detail-section selectors');
  selectors.append(selector('week', plan.weeks, week,
    button('Add week', () => openEditor('week', `${plansPath}/${plan.id}/weeks`))));
  if (week) {
    selectors.append(selector('session', week.sessions, session,
      button('Add session', () => openEditor('session', `/training-weeks/${week.id}/sessions`))));
  }
  detail.replaceChildren(heading, selectors);
  if (session) detail.append(sessionDetails(session));
  else detail.append(node('p', 'empty', week ? 'Add a session to this week.' : 'Add a week to organize this plan.'));
}

function selector(type, items, selectedItem, add) {
  const section = node('div', 'selector-row');
  if (items.length) {
    const label = node('label', '', type === 'week' ? 'Week' : 'Session');
    const control = node('select');
    control.id = type + '-selector';
    items.forEach(item => control.add(new Option(nameOf(type, item), String(item.id))));
    control.value = selectedItem.id;
    control.addEventListener('change', () => select(type, Number(control.value)));
    label.append(control);
    section.append(label);
  }
  section.append(actions(add, ...(selectedItem ? editActions(type, selectedItem) : [])));
  return section;
}

function editActions(type, item) {
  const { label, path } = types[type];
  return [
    button('Edit', () => openEditor(type, `${path}/${item.id}`, item), '', `Edit ${label}: ${nameOf(type, item)}`),
    button('Delete', () => openDelete(type, item), 'danger', `Delete ${label}: ${nameOf(type, item)}`)
  ];
}

const dateFormat = new Intl.DateTimeFormat('en', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'UTC' });
function sessionDetails(session) {
  const info = node('section', 'detail-section');
  const heading = node('div', 'detail-heading');
  heading.append(node('h3', '', session.name));
  if (session.status === 'DRAFT') {
    heading.append(button('Publish', () => openPublish(session), 'primary'));
  }
  const published = session.status === 'PUBLISHED';
  const facts = node('div', 'session-facts');
  const date = node('time', '', dateFormat.format(new Date(session.scheduledAt + 'Z')));
  date.dateTime = session.scheduledAt;
  facts.append(node('strong', published ? 'session-status published' : 'session-status', published ? 'Published' : 'Draft'),
    date, node('span', '', `Total duration: ${session.durationMinutes} min`));
  info.append(heading, facts, node('p', 'session-objective', session.objective));

  const blocks = node('section', 'detail-section');
  const blockHeading = node('div', 'detail-heading');
  blockHeading.append(node('h3', '', 'Training blocks'),
    button('Add block', () => openEditor('block', `/training-sessions/${session.id}/blocks`)));
  blocks.append(blockHeading);
  if (session.blocks.length) {
    blocks.append(tree(session.blocks));
  } else {
    blocks.append(node('p', 'hint', 'Add a block to start building this session.'));
  }

  const result = document.createDocumentFragment();
  result.append(info, blocks);
  return result;
}

function tree(components, depth = 0) {
  const list = node('ul', depth === 0 ? 'training-tree' : '');
  for (const component of components) {
    const block = component.type === 'BLOCK';
    const item = node('li');
    const row = node('div', block ? 'tree-row block' : 'tree-row');
    row.style.setProperty('--indent', `${Math.min(depth, 4) * .85}rem`);
    const title = node('div', 'tree-title');
    title.append(node('strong', '', component.name),
      node('span', '', `${block ? 'Block' : 'Exercise'} · ${component.durationMinutes} min`));
    const controls = actions();
    if (block) {
      const path = `/training-blocks/${component.id}`;
      controls.append(
        button('Add sub-block', () => openEditor('block', `${path}/blocks`), '', `Add sub-block to ${component.name}`),
        button('Add exercise', () => openEditor('exercise', `${path}/exercises`), '', `Add exercise to ${component.name}`)
      );
    }
    controls.append(...editActions(block ? 'block' : 'exercise', component));
    row.append(title, controls);
    item.append(row);
    if (block && component.components.length) item.append(tree(component.components, depth + 1));
    list.append(item);
  }
  return list;
}

function openDialog(title, copy, submitText, handler, danger = false) {
  action = handler;
  element('plan-dialog-title').textContent = title;
  element('plan-fields').replaceChildren();
  showMessage(element('plan-dialog-copy'), copy);
  showMessage(element('plan-form-message'), '');
  submit.textContent = submitText;
  submit.className = danger ? 'danger-fill' : 'primary';
  submit.disabled = false;
  dialog.showModal();
  cancel.focus();
}

async function openEditor(type, path, item) {
  const edit = Boolean(item);
  const { label } = types[type];
  const title = `${edit ? 'Edit' : 'Add'} ${label}`;
  openDialog(title, '', 'Save', async () => {
    const payload = Object.fromEntries(new FormData(form));
    for (const name of Object.keys(payload)) {
      payload[name] = ['number', 'select'].includes(fields[name].type)
        ? Number(payload[name])
        : payload[name].trim();
    }
    const result = await request(path, edit ? 'PUT' : 'POST', payload);
    if (!edit && ['plan', 'week', 'session'].includes(type)) {
      selected[type] = result.id;
    }
    return `${label[0].toUpperCase() + label.slice(1)} ${edit ? 'updated' : 'added'}.`;
  });

  // Exercise choices are refreshed on open so they match the library.
  if (type === 'exercise') {
    submit.disabled = true;
    const loadingAction = action;
    try {
      const library = await request('/exercises');
      if (!dialog.open || action !== loadingAction) return;
      if (!library.length) {
        showMessage(element('plan-form-message'), 'Add an exercise in the Exercises library first.', true);
        return;
      }
      addFields(type, item, library);
      submit.disabled = false;
    } catch (error) {
      if (dialog.open && action === loadingAction) showError(element('plan-form-message'), error);
    }
  } else {
    addFields(type, item);
  }
}

function addFields(type, item, library = []) {
  const container = element('plan-fields');
  for (const name of types[type].fields) {
    const config = fields[name];
    const label = node('label', '', config.label);
    const control = node(['select', 'textarea'].includes(config.type) ? config.type : 'input');
    const error = node('small');
    error.id = `plan-error-${name}`;
    error.dataset.error = name;
    control.setAttribute('aria-describedby', error.id);
    control.name = name;
    control.required = true;
    if (control.tagName === 'INPUT') control.type = config.type;
    if (config.maxLength) control.maxLength = config.maxLength;
    if (config.type === 'number') {
      control.min = '1';
      control.max = '2147483647';
    }
    if (config.type === 'datetime-local') control.step = '1';
    if (config.type === 'textarea') control.rows = 3;
    if (config.type === 'select') {
      library.forEach(exercise => control.add(new Option(exercise.name, String(exercise.id))));
    }
    if (item) control.value = item[name];
    label.append(control, error);
    container.append(label);
  }
  if (type === 'exercise' && !item) {
    const select = form.elements.namedItem('exerciseId');
    const duration = form.elements.namedItem('durationMinutes');
    const useRecommendation = () => {
      duration.value = library.find(exercise => exercise.id === Number(select.value)).recommendedDurationMinutes;
    };
    select.addEventListener('change', useRecommendation);
    useRecommendation();
  }
  container.querySelector('input, select, textarea')?.focus();
}

function openDelete(type, item) {
  const { label, path } = types[type];
  const descendants = type === 'exercise' ? '' : ' Any items inside it will also be deleted.';
  openDialog(`Delete ${label}?`, `Delete “${nameOf(type, item)}”?${descendants}`, `Delete ${label}`, async () => {
    await request(`${path}/${item.id}`, 'DELETE');
    return 'Deleted successfully.';
  }, true);
}

function openPublish(session) {
  openDialog('Publish session?', `Publish “${session.name}”?`, 'Publish session', async () => {
    await request(`/training-sessions/${session.id}/publish`, 'POST');
    return 'Session published.';
  });
}

function clearFieldErrors() {
  for (const hint of form.querySelectorAll('[data-error]')) {
    hint.textContent = '';
    form.elements.namedItem(hint.dataset.error).removeAttribute('aria-invalid');
  }
}

form.addEventListener('submit', async event => {
  event.preventDefault();
  if (submit.disabled) return;
  submit.disabled = true;
  cancel.disabled = true;
  clearFieldErrors();
  showMessage(element('plan-form-message'), '');
  try {
    const success = await action();
    dialog.close();
    showMessage(notice, success);
    try {
      await loadPlans();
    } catch (error) {
      showMessage(notice, `${success} Could not refresh the plans. Reload the page to try again.`, true);
    }
  } catch (error) {
    showError(element('plan-form-message'), error);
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
  } finally {
    submit.disabled = false;
    cancel.disabled = false;
  }
});

dialog.addEventListener('cancel', event => {
  if (cancel.disabled) event.preventDefault();
});
cancel.addEventListener('click', () => dialog.close());
element('add-plan').addEventListener('click', () => openEditor('plan', plansPath));
loadPlans().catch(() => {
  element('plan-list-state').textContent = 'Could not load plans.';
  element('plan-detail').replaceChildren(node('p', 'empty', 'Refresh the page to try again.'));
});
