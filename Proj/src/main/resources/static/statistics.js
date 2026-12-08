const element = id => document.getElementById(id);
const planSelect = element('statistics-plan');
const weekSelect = element('statistics-week');
const sessionSelect = element('statistics-session');
const results = element('statistics-results');
const state = element('statistics-state');
const categories = [
  ['TECHNICAL', 'Technical'], ['TACTICAL', 'Tactical'],
  ['PHYSICAL', 'Physical'], ['RECOVERY', 'Recovery']
];
const numbers = new Intl.NumberFormat('en');

let plans = [];
let pending;

async function get(path, signal) {
  const response = await fetch('/api' + path, { signal });
  if (!response.ok) throw new Error(`Request failed (${response.status})`);
  return response.json();
}

function setState(message, error = false) {
  state.textContent = message;
  state.classList.toggle('error', error);
  state.hidden = !message;
}

function setOptions(select, options, placeholder) {
  select.replaceChildren();
  if (placeholder) select.add(new Option(placeholder, ''));
  for (const [label, value] of options) select.add(new Option(label, value));
  select.disabled = options.length === 0;
}

function currentPlan() {
  return plans.find(plan => String(plan.id) === planSelect.value);
}

function currentWeek() {
  return currentPlan()?.weeks.find(week => String(week.id) === weekSelect.value);
}

function updateWeeks() {
  const weeks = currentPlan()?.weeks ?? [];
  setOptions(weekSelect, weeks.map(week => [`Week ${week.weekNumber}`, week.id]),
    weeks.length ? 'All weeks' : 'No weeks');
  updateSessions();
}

function updateSessions() {
  const sessions = currentWeek()?.sessions ?? [];
  setOptions(sessionSelect, sessions.map(session => [session.name, session.id]),
    currentWeek() && !sessions.length ? 'No sessions' : 'All sessions');
}

function selectedScope() {
  const plan = currentPlan();
  if (!plan) return null;
  const week = currentWeek();
  const session = week?.sessions.find(session => String(session.id) === sessionSelect.value);
  if (session) return { heading: session.name, path: `/training-sessions/${session.id}` };
  if (week) return { heading: `${plan.name} · Week ${week.weekNumber}`, path: `/training-weeks/${week.id}` };
  return { heading: plan.name, path: `/training-plans/${plan.id}` };
}

function renderCategory(label, duration, total) {
  const row = document.createElement('li');
  const summary = document.createElement('div');
  summary.className = 'statistics-category';
  const name = document.createElement('strong');
  name.textContent = label;
  const value = document.createElement('span');
  value.textContent = `${numbers.format(duration)} min`;
  summary.append(name, value);
  const track = document.createElement('div');
  track.className = 'bar-track';
  track.setAttribute('aria-hidden', 'true');
  const fill = document.createElement('div');
  fill.className = 'bar-fill';
  fill.style.width = `${total ? 100 * duration / total : 0}%`;
  track.append(fill);
  row.append(summary, track);
  return row;
}

function render(scope, report) {
  const total = report.totalDurationMinutes;
  element('statistics-scope').textContent = scope.heading;
  element('total-duration').textContent = `${numbers.format(total)} min`;
  element('total-exercises').textContent = numbers.format(report.exerciseCount);
  element('empty-duration').hidden = total !== 0;
  element('category-breakdown').replaceChildren(...categories.map(([key, label]) =>
    renderCategory(label, report.durationMinutesByCategory[key] ?? 0, total)));
  results.hidden = false;
  setState('');
}

async function loadStatistics() {
  pending?.abort();
  const scope = selectedScope();
  if (!scope) return;
  const controller = new AbortController();
  pending = controller;
  results.hidden = true;
  setState('Loading statistics…');
  try {
    const report = await get(scope.path + '/statistics', controller.signal);
    if (!controller.signal.aborted) render(scope, report);
  } catch {
    if (!controller.signal.aborted) setState('Could not load statistics. Change the selection or refresh the page.', true);
  }
}

async function initialize() {
  try {
    plans = await get('/training-plans');
    setOptions(planSelect, plans.map(plan => [plan.name, plan.id]), plans.length ? null : 'No plans');
    updateWeeks();
    if (plans.length) {
      await loadStatistics();
    } else {
      element('statistics-empty').hidden = false;
      setState('');
    }
  } catch {
    setState('Could not load training plans. Refresh the page to try again.', true);
  }
}

planSelect.addEventListener('change', () => {
  updateWeeks();
  void loadStatistics();
});
weekSelect.addEventListener('change', () => {
  updateSessions();
  void loadStatistics();
});
sessionSelect.addEventListener('change', loadStatistics);
void initialize();
