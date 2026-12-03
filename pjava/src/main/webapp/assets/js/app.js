// Menu toggle (mobile)
document.getElementById('menuBtn')?.addEventListener('click', () => {
  document.getElementById('sidebar')?.classList.toggle('open');
  document.getElementById('mainNav')?.classList.toggle('open');
});
// Confirm dialogs: <form data-confirm="Are you sure?">
document.addEventListener('submit', e => {
  const msg = e.target.dataset.confirm;
  if (msg && !confirm(msg)) e.preventDefault();
});
