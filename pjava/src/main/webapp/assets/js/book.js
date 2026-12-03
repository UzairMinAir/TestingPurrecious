// Booking wizard. Data comes from window.BOOK (set by book.jsp).
(function () {
  const { services: SERVICES, pets: PETS, outlets: OUTLETS, schedules: SCHEDULES, pre } = window.BOOK;
  const S = { step: 1, type: 'Boarding', service: null, pet: null, outlet: null, schedule: null };
  const $ = id => document.getElementById(id);
  const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const rm = n => 'RM ' + Number(n).toFixed(2);
  const fmtD = d => new Date(d + 'T00:00:00').toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' });
  const fmtT = t => { const [h, m] = t.split(':'); const x = +h; return ((x % 12) || 12) + ':' + m + ' ' + (x < 12 ? 'AM' : 'PM'); };
  const svc = () => SERVICES.find(s => s.serviceID === S.service);
  const sch = () => SCHEDULES.find(s => s.scheduleID === S.schedule);

  function renderServices() {
    $('serviceList').innerHTML = SERVICES.filter(s => s.serviceType === S.type).map(s =>
      `<button type="button" class="opt ${S.service === s.serviceID ? 'sel' : ''}" data-id="${s.serviceID}">
        <span class="ico">${S.type === 'Boarding' ? '🛏' : '✂️'}</span>
        <span class="grow"><b>${esc(s.serviceName)}</b><br><small>${esc(s.serviceDesc)}</small></span>
        <span class="price">${rm(s.price)} / ${S.type === 'Boarding' ? 'night' : 'session'}</span></button>`).join('');
  }
  function renderPets() {
    $('petList').innerHTML = PETS.map(p => `<button type="button" class="opt petopt ${S.pet === p.petID ? 'sel' : ''}" data-id="${p.petID}">
      <span class="ico">🐱</span><b>${esc(p.petName)}</b><small>${esc(p.breed)}</small></button>`).join('');
  }
  function renderOutlets() {
    const s = svc();
    $('outletList').innerHTML = OUTLETS.filter(o => !s.outletID || s.outletID === o.outletID).map(o =>
      `<button type="button" class="opt ${S.outlet === o.outletID ? 'sel' : ''}" data-id="${o.outletID}"><span class="ico">📍</span>
       <span class="grow"><b>${esc(o.outletName)}</b><br><small>${esc(o.outletAddress)}</small></span></button>`).join('');
    const list = SCHEDULES.filter(x => x.outletID === S.outlet);
    $('f_slot').innerHTML = '<option value="">' + (S.outlet ? (list.length ? 'Select a date and time' : 'No open slots at this branch') : 'Choose a branch first') + '</option>' +
      list.map(x => `<option value="${x.scheduleID}" ${S.schedule === x.scheduleID ? 'selected' : ''}>${fmtD(x.scheduleDate)} · ${fmtT(x.startTime)} – ${fmtT(x.endTime)} (${x.availableSlot} left)</option>`).join('');
    const boarding = s.serviceType === 'Boarding';
    $('outWrap').hidden = !boarding;
    if (boarding && sch()) { const d = new Date(sch().scheduleDate + 'T00:00:00'); d.setDate(d.getDate() + 1); $('f_out').min = d.toISOString().slice(0, 10); }
  }
  const nights = () => { const s = sch(), o = $('f_out').value; return s && o ? Math.round((new Date(o) - new Date(s.scheduleDate)) / 864e5) : 0; };
  function renderSummary() {
    const s = svc(), p = PETS.find(x => x.petID === S.pet), o = OUTLETS.find(x => x.outletID === S.outlet), c = sch(), b = s.serviceType === 'Boarding';
    const n = b ? nights() : 1, total = b ? n * s.price : s.price;
    const row = (a, v) => `<div class="sumline"><span>${a}</span><span>${v}</span></div>`;
    $('summary').innerHTML = row('Cat', esc(p.petName) + ' (' + esc(p.breed) + ')') + row('Service', esc(s.serviceName)) + row('Branch', esc(o.outletName)) +
      row(b ? 'Check-in' : 'Appointment', fmtD(c.scheduleDate) + ', ' + fmtT(c.startTime)) +
      (b ? row('Check-out', fmtD($('f_out').value)) + row('Duration', n + (n === 1 ? ' night' : ' nights')) : '') +
      `<div class="sumline total"><span>Total Amount</span><span>${rm(total)}</span></div>`;
  }
  function validate() {
    if (S.step === 1 && !S.service) return 'Please select a service.';
    if (S.step === 2 && !S.pet) return 'Please select a cat.';
    if (S.step === 3) {
      if (!S.outlet) return 'Please choose a branch.';
      if (!S.schedule) return 'Please choose a check-in date and time.';
      if (svc().serviceType === 'Boarding') { if (!$('f_out').value) return 'Please choose a check-out date.'; if (nights() < 1) return 'Check-out must be after check-in.'; }
    }
    return '';
  }
  function show() {
    document.querySelectorAll('[data-step]').forEach(el => el.hidden = +el.dataset.step !== S.step);
    [...$('steps').children].forEach((el, i) => { el.className = i + 1 < S.step ? 'done' : (i + 1 === S.step ? 'now' : ''); });
    $('backBtn').hidden = S.step === 1;
    $('nextBtn').textContent = S.step === 4 ? 'Confirm & Pay' : 'Next →';
    if (S.step === 3) renderOutlets();
    if (S.step === 4) renderSummary();
    $('f_service').value = S.service || ''; $('f_pet').value = S.pet || ''; $('f_schedule').value = S.schedule || '';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
  document.querySelectorAll('.seg button').forEach(b => b.onclick = () => {
    S.type = b.dataset.type;
    document.querySelectorAll('.seg button').forEach(x => x.classList.toggle('on', x === b));
    if (S.service && svc().serviceType !== S.type) S.service = null;
    renderServices();
  });
  $('serviceList').onclick = e => { const b = e.target.closest('.opt'); if (b) { S.service = +b.dataset.id; S.outlet = S.schedule = null; renderServices(); } };
  $('petList').onclick = e => { const b = e.target.closest('.opt'); if (b) { S.pet = +b.dataset.id; renderPets(); } };
  $('outletList').onclick = e => { const b = e.target.closest('.opt'); if (b) { S.outlet = +b.dataset.id; S.schedule = null; renderOutlets(); } };
  $('f_slot').onchange = e => { S.schedule = +e.target.value || null; renderOutlets(); };
  $('backBtn').onclick = () => { S.step--; $('stepError').hidden = true; show(); };
  $('nextBtn').onclick = () => {
    const err = validate(); $('stepError').hidden = !err; $('stepError').textContent = err; if (err) return;
    if (S.step === 4) { $('bookForm').submit(); return; }
    S.step++; show();
  };
  const ps = SERVICES.find(s => s.serviceID === pre.service);
  if (ps) { S.type = ps.serviceType; S.service = ps.serviceID; document.querySelectorAll('.seg button').forEach(x => x.classList.toggle('on', x.dataset.type === S.type)); }
  if (PETS.some(p => p.petID === pre.pet)) S.pet = pre.pet;
  renderServices(); renderPets(); show();
})();
