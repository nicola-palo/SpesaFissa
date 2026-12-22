const screens = [...document.querySelectorAll('.screen')];
const bottomNav = document.querySelector('#bottom-nav');
const navItems = [...document.querySelectorAll('.nav-item')];
const toast = document.querySelector('#toast');
const mainScreens = ['home', 'payments', 'agenda', 'settings'];
const screenNames = {
  home: 'Home',
  payments: 'Pagamenti',
  agenda: 'Scadenze',
  settings: 'Impostazioni',
  history: 'Storico mensile',
  export: 'Esporta dati',
  detail: 'Dettaglio',
  add: 'Nuovo pagamento'
};

let navigationStack = ['home'];
let currentScreen = 'home';
let activeFilter = 'all';
let toastTimer;
let deleteTrigger = null;

function renderScreen(name) {
  const nextScreen = document.querySelector(`#screen-${name}`);
  if (!nextScreen) return;

  currentScreen = name;
  document.querySelector('#delete-dialog').hidden = true;
  deleteTrigger = null;
  screens.forEach(screen => screen.classList.toggle('active', screen === nextScreen));
  nextScreen.scrollTop = 0;
  if (nextScreen.classList.contains('no-nav')) {
    nextScreen.querySelectorAll('.history-screen, .screen-content, .payment-form, .export-content').forEach(area => {
      area.scrollTop = 0;
    });
  }

  const showNavigation = mainScreens.includes(name);
  bottomNav.hidden = !showNavigation;
  navItems.forEach(item => {
    const isActive = item.dataset.nav === name;
    item.classList.toggle('active', isActive);
    if (isActive) item.setAttribute('aria-current', 'page');
    else item.removeAttribute('aria-current');
  });

  document.title = `${screenNames[name]} · CasaChiara Mock`;
}

function navigate(name) {
  if (!screenNames[name]) return;
  if (mainScreens.includes(name)) navigationStack = [name];
  else if (currentScreen !== name) navigationStack.push(name);
  renderScreen(name);
}

function goBack() {
  if (navigationStack.length > 1) navigationStack.pop();
  renderScreen(navigationStack[navigationStack.length - 1]);
}

function showToast(message) {
  window.clearTimeout(toastTimer);
  toast.textContent = message;
  toast.classList.add('show');
  toastTimer = window.setTimeout(() => toast.classList.remove('show'), 2800);
}

function openPayment(data) {
  document.querySelector('#detail-name').textContent = data.name;
  document.querySelector('#detail-amount').textContent = `€ ${data.amount}`;
  document.querySelector('#detail-category').textContent = `${data.category} · ${data.frequency}`.toUpperCase();
  document.querySelector('#detail-frequency').textContent = data.frequency;
  document.querySelector('#detail-due').textContent = data.due;
  document.querySelector('#history-amount-one').textContent = `€ ${data.amount}`;
  document.querySelector('#history-amount-two').textContent = `€ ${data.amount}`;

  const status = document.querySelector('#detail-status');
  const isPaid = data.state === 'paid';
  status.className = `detail-status ${isPaid ? 'paid' : 'upcoming'}`;
  status.innerHTML = `<i></i>${isPaid ? 'Pagato' : 'Prossimo pagamento'} · ${data.due}`;
  document.querySelector('#detail-state').textContent = isPaid ? 'Pagato' : 'Attivo';

  const icon = document.querySelector('#detail-icon');
  icon.className = `payment-icon detail-icon tone-${data.tone}`;
  document.querySelector('#detail-icon-use').setAttribute('href', `#i-${data.icon}`);

  const payButton = document.querySelector('#detail-pay');
  payButton.disabled = isPaid;
  payButton.querySelector('span').textContent = isPaid ? 'Pagamento registrato' : 'Segna come pagato';
  navigate('detail');
}

function filterPayments() {
  const query = document.querySelector('#payment-search').value.trim().toLocaleLowerCase('it');
  const cards = [...document.querySelectorAll('#payments-list .payment-card')];
  let visibleCount = 0;

  cards.forEach(card => {
    const matchesFilter = activeFilter === 'all' || card.dataset.state === activeFilter;
    const searchableText = `${card.dataset.name} ${card.dataset.category}`.toLocaleLowerCase('it');
    const matchesSearch = searchableText.includes(query);
    const visible = matchesFilter && matchesSearch;
    card.hidden = !visible;
    if (visible) visibleCount += 1;
  });

  document.querySelector('#result-count').textContent = `${visibleCount} ${visibleCount === 1 ? 'pagamento' : 'pagamenti'}`;
  document.querySelector('#empty-state').hidden = visibleCount !== 0;
}

function exportMonthInputs() {
  return [...document.querySelectorAll('[data-export-month]')];
}

function updateExportSelection() {
  const inputs = exportMonthInputs();
  const selectedCount = inputs.filter(input => input.checked).length;
  const monthLabel = selectedCount === 1 ? 'mese' : 'mesi';
  const submitButton = document.querySelector('#export-submit');

  document.querySelector('#export-selected-count').textContent = `${selectedCount} ${monthLabel}`;
  document.querySelector('#export-submit-label').textContent = selectedCount === 0 ? 'Seleziona un mese' : `Esporta ${selectedCount} ${monthLabel}`;
  submitButton.disabled = selectedCount === 0;

  document.querySelectorAll('[data-year-toggle]').forEach(toggle => {
    const year = toggle.dataset.yearToggle;
    const yearInputs = inputs.filter(input => input.dataset.year === year);
    const yearSelected = yearInputs.filter(input => input.checked).length;
    toggle.checked = yearSelected === yearInputs.length;
    toggle.indeterminate = yearSelected > 0 && yearSelected < yearInputs.length;
    document.querySelector(`#year-count-${year}`).textContent = `${yearSelected} ${yearSelected === 1 ? 'mese selezionato' : 'mesi selezionati'}`;
  });
}

function setAllExportMonths(selected) {
  exportMonthInputs().forEach(input => {
    input.checked = selected;
  });
  updateExportSelection();
}

function openDeleteDialog(trigger) {
  deleteTrigger = trigger;
  document.querySelector('#delete-payment-name').textContent = document.querySelector('#detail-name').textContent;
  document.querySelector('#delete-payment-amount').textContent = document.querySelector('#detail-amount').textContent;
  document.querySelector('#delete-dialog').hidden = false;
  document.querySelector('#delete-cancel').focus();
}

function closeDeleteDialog() {
  const dialog = document.querySelector('#delete-dialog');
  if (dialog.hidden) return;
  dialog.hidden = true;
  if (deleteTrigger) deleteTrigger.focus();
  deleteTrigger = null;
}

document.addEventListener('click', event => {
  if (event.target.id === 'delete-dialog') {
    closeDeleteDialog();
    return;
  }

  const navigationButton = event.target.closest('[data-nav]');
  if (navigationButton) {
    navigate(navigationButton.dataset.nav);
    return;
  }

  const paymentButton = event.target.closest('[data-payment]');
  if (paymentButton) {
    openPayment(paymentButton.dataset);
    return;
  }

  const filterButton = event.target.closest('[data-filter]');
  if (filterButton) {
    activeFilter = filterButton.dataset.filter;
    document.querySelectorAll('[data-filter]').forEach(button => button.classList.toggle('active', button === filterButton));
    filterPayments();
    return;
  }

  const actionButton = event.target.closest('[data-action]');
  if (!actionButton) return;

  switch (actionButton.dataset.action) {
    case 'back':
      goBack();
      break;
    case 'toast':
      showToast(actionButton.dataset.message);
      break;
    case 'paid':
      showToast('Azione simulata: nel mock nessun pagamento viene modificato.');
      break;
    case 'export-all':
      setAllExportMonths(true);
      break;
    case 'export-none':
      setAllExportMonths(false);
      break;
    case 'delete-payment':
      openDeleteDialog(actionButton);
      break;
    case 'close-delete':
      closeDeleteDialog();
      break;
    case 'confirm-delete':
      closeDeleteDialog();
      showToast('Eliminazione simulata: nessun pagamento è stato rimosso.');
      break;
  }
});

document.querySelector('#payment-search').addEventListener('input', filterPayments);

document.querySelectorAll('[data-preference]').forEach(input => {
  input.addEventListener('change', () => {
    showToast(`${input.dataset.preference}: preferenza simulata, non salvata.`);
  });
});

document.querySelector('#payment-form').addEventListener('submit', event => {
  event.preventDefault();
  showToast('Flusso completato: nella app reale qui verrà salvato il pagamento.');
  goBack();
});

document.querySelectorAll('[data-export-month]').forEach(input => {
  input.addEventListener('change', updateExportSelection);
});

document.querySelectorAll('[data-year-toggle]').forEach(toggle => {
  toggle.addEventListener('change', () => {
    const selected = toggle.checked;
    exportMonthInputs().filter(input => input.dataset.year === toggle.dataset.yearToggle).forEach(input => {
      input.checked = selected;
    });
    updateExportSelection();
  });
});

document.querySelector('#export-form').addEventListener('submit', event => {
  event.preventDefault();
  const selectedCount = exportMonthInputs().filter(input => input.checked).length;
  if (selectedCount === 0) return;
  showToast(`Export simulato: ${selectedCount} ${selectedCount === 1 ? 'mese' : 'mesi'} in un unico CSV. Nessun file viene creato.`);
  goBack();
});

document.addEventListener('keydown', event => {
  if (event.key === 'Escape') closeDeleteDialog();
});

updateExportSelection();
renderScreen('home');
