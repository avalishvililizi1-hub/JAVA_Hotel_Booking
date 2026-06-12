'use strict';

const API = '';  // same origin

// ══════════════════════════════════════════════
//                  TAB ROUTING
// ══════════════════════════════════════════════

document.querySelectorAll('.tab-btn').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(s => s.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
    if (btn.dataset.tab === 'rooms')        loadRooms();
    if (btn.dataset.tab === 'guests')       loadGuests();
    if (btn.dataset.tab === 'reservations') loadReservations();
  });
});

// Load data for the default active tab on page load
window.addEventListener('DOMContentLoaded', () => {
  loadRooms();
  // Pre-populate dates in new reservation form
  const today = new Date().toISOString().split('T')[0];
  const tomorrow = new Date(Date.now() + 86400000).toISOString().split('T')[0];
  document.querySelector('#form-new-reservation [name="checkIn"]').value = today;
  document.querySelector('#form-new-reservation [name="checkOut"]').value = tomorrow;
});

// ══════════════════════════════════════════════
//                  ROOMS
// ══════════════════════════════════════════════

async function loadRooms() {
  const rows = document.getElementById('rooms-tbody');
  rows.innerHTML = '<tr><td colspan="7" class="loading">Loading…</td></tr>';
  try {
    const rooms = await get('/api/rooms');
    rows.innerHTML = '';
    if (!rooms.length) {
      rows.innerHTML = '<tr><td colspan="7" class="empty">No rooms found.</td></tr>';
      return;
    }
    rooms.forEach(r => {
      const tr = document.createElement('tr');
      const status = r.available
        ? '<span class="badge badge-available">Available</span>'
        : '<span class="badge badge-occupied">Occupied</span>';
      tr.innerHTML = `
        <td><strong>${r.roomNumber}</strong></td>
        <td>${r.type}</td>
        <td>${r.floor}</td>
        <td>$${r.pricePerNight.toFixed(2)}</td>
        <td>${status}</td>
        <td class="desc-cell">${r.description}</td>
        <td>
          <div class="action-btns">
            <button class="btn btn-sm btn-primary" onclick="openEditRoom('${r.roomNumber}',${r.floor},${r.pricePerNight})">Edit</button>
            <button class="btn btn-sm btn-danger" onclick="deleteRoom('${r.roomNumber}')">Delete</button>
          </div>
        </td>`;
      rows.appendChild(tr);
    });
  } catch (e) {
    rows.innerHTML = `<tr><td colspan="7" class="error">${e.message}</td></tr>`;
  }
}

function toggleRoomExtras(sel) {
  document.getElementById('room-extra-standard').style.display = sel.value === 'Standard' ? '' : 'none';
  document.getElementById('room-extra-deluxe').style.display   = sel.value === 'Deluxe'   ? '' : 'none';
  document.getElementById('room-extra-suite').style.display    = sel.value === 'Suite'    ? '' : 'none';
}

async function submitAddRoom(e) {
  e.preventDefault();
  const f = e.target;
  const type = f.type.value;
  const body = {
    roomNumber: f.roomNumber.value.trim(),
    type,
    floor: f.floor.value,
    pricePerNight: f.pricePerNight.value,
    extraFlag: type === 'Deluxe' ? String(f.extraFlag?.checked ?? false)
             : type === 'Suite'  ? String(f.extraFlag2?.checked ?? false)
             : 'false',
    extraValue: type === 'Suite' ? (f.extraValue2?.value ?? '2') : (f.extraValue?.value ?? '2')
  };
  try {
    await post('/api/rooms', body);
    closeModal('modal-add-room');
    f.reset();
    toggleRoomExtras(f.type);
    loadRooms();
    toast('Room ' + body.roomNumber + ' added!', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

function openEditRoom(num, floor, price) {
  const f = document.getElementById('form-edit-room');
  f.roomNumber.value    = num;
  f.floor.value         = floor;
  f.pricePerNight.value = price;
  openModal('modal-edit-room');
}

async function submitEditRoom(e) {
  e.preventDefault();
  const f = e.target;
  const num = f.roomNumber.value;
  try {
    await put(`/api/rooms/${num}`, { floor: f.floor.value, pricePerNight: f.pricePerNight.value });
    closeModal('modal-edit-room');
    loadRooms();
    toast('Room ' + num + ' updated.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

async function deleteRoom(num) {
  if (!confirm(`Delete room ${num}?`)) return;
  try {
    await del(`/api/rooms/${num}`);
    loadRooms();
    toast('Room ' + num + ' deleted.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

// ══════════════════════════════════════════════
//                  GUESTS
// ══════════════════════════════════════════════

async function loadGuests(guests) {
  const rows = document.getElementById('guests-tbody');
  rows.innerHTML = '<tr><td colspan="6" class="loading">Loading…</td></tr>';
  try {
    const data = guests ?? await get('/api/guests');
    rows.innerHTML = '';
    if (!data.length) {
      rows.innerHTML = '<tr><td colspan="6" class="empty">No guests found.</td></tr>';
      return;
    }
    data.forEach(g => {
      const tr = document.createElement('tr');
      tr.innerHTML = `
        <td><code>${g.guestId}</code></td>
        <td><strong>${g.name}</strong></td>
        <td>${g.email}</td>
        <td>${g.phone}</td>
        <td>${g.nationality}</td>
        <td>
          <div class="action-btns">
            <button class="btn btn-sm btn-primary" onclick='openEditGuest(${JSON.stringify(g)})'>Edit</button>
            <button class="btn btn-sm btn-danger" onclick="deleteGuest('${g.guestId}','${g.name.replace(/'/g,"\\'")}')">Delete</button>
          </div>
        </td>`;
      rows.appendChild(tr);
    });
  } catch (e) {
    rows.innerHTML = `<tr><td colspan="6" class="error">${e.message}</td></tr>`;
  }
}

async function searchGuests() {
  const q = document.getElementById('guest-search').value.trim();
  if (!q) { loadGuests(); return; }
  try {
    const results = await get(`/api/guests/search?q=${encodeURIComponent(q)}`);
    loadGuests(results);
  } catch (e) { toast(e.message, 'error'); }
}

function clearGuestSearch() {
  document.getElementById('guest-search').value = '';
  loadGuests();
}

async function submitAddGuest(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const g = await post('/api/guests', {
      name: f.name.value, email: f.email.value,
      phone: f.phone.value, nationality: f.nationality.value
    });
    closeModal('modal-add-guest');
    f.reset();
    loadGuests();
    toast(`Guest ${g.name} added (ID: ${g.guestId})`, 'success');
  } catch (err) { toast(err.message, 'error'); }
}

function openEditGuest(g) {
  const f = document.getElementById('form-edit-guest');
  f.guestId.value     = g.guestId;
  f.name.value        = g.name;
  f.email.value       = g.email;
  f.phone.value       = g.phone;
  f.nationality.value = g.nationality;
  openModal('modal-edit-guest');
}

async function submitEditGuest(e) {
  e.preventDefault();
  const f = e.target;
  const id = f.guestId.value;
  try {
    await put(`/api/guests/${id}`, {
      name: f.name.value, email: f.email.value,
      phone: f.phone.value, nationality: f.nationality.value
    });
    closeModal('modal-edit-guest');
    loadGuests();
    toast('Guest updated.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

async function deleteGuest(id, name) {
  if (!confirm(`Delete guest ${name}?`)) return;
  try {
    await del(`/api/guests/${id}`);
    loadGuests();
    toast('Guest deleted.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

// ══════════════════════════════════════════════
//               RESERVATIONS
// ══════════════════════════════════════════════

const STATUS_BADGE = {
  CONFIRMED:  'badge-confirmed',
  PENDING:    'badge-pending',
  CANCELLED:  'badge-cancelled',
  COMPLETED:  'badge-completed'
};

async function loadReservations(reservations) {
  const rows = document.getElementById('reservations-tbody');
  rows.innerHTML = '<tr><td colspan="10" class="loading">Loading…</td></tr>';
  try {
    const data = reservations ?? await get('/api/reservations');
    rows.innerHTML = '';
    if (!data.length) {
      rows.innerHTML = '<tr><td colspan="10" class="empty">No reservations found.</td></tr>';
      return;
    }
    data.forEach(r => {
      const tr = document.createElement('tr');
      const badge = STATUS_BADGE[r.status] || 'badge-info';
      tr.innerHTML = `
        <td><code>${r.reservationId}</code></td>
        <td>${r.guestName}</td>
        <td><strong>${r.roomNumber}</strong></td>
        <td>${r.roomType}</td>
        <td>${r.checkIn}</td>
        <td>${r.checkOut}</td>
        <td>${r.nights}</td>
        <td>$${r.totalPrice.toFixed(2)}</td>
        <td><span class="badge ${badge}">${r.status}</span></td>
        <td>
          <div class="action-btns">
            <button class="btn btn-sm btn-warning" onclick="openChangeStatus('${r.reservationId}','${r.status}')">Status</button>
            <button class="btn btn-sm btn-danger"  onclick="cancelReservation('${r.reservationId}')">Cancel</button>
          </div>
        </td>`;
      rows.appendChild(tr);
    });
  } catch (e) {
    rows.innerHTML = `<tr><td colspan="10" class="error">${e.message}</td></tr>`;
  }
}

async function searchReservations() {
  const q = document.getElementById('res-search').value.trim();
  if (!q) { loadReservations(); return; }
  try {
    const results = await get(`/api/reservations/search?q=${encodeURIComponent(q)}`);
    loadReservations(results);
  } catch (e) { toast(e.message, 'error'); }
}

function clearResSearch() {
  document.getElementById('res-search').value = '';
  loadReservations();
}

async function openNewReservationModal() {
  const [guests, rooms] = await Promise.all([
    get('/api/guests'),
    get('/api/rooms')
  ]);
  const availableRooms = rooms.filter(r => r.available);

  const guestSel = document.getElementById('res-guest-select');
  const roomSel  = document.getElementById('res-room-select');
  guestSel.innerHTML = guests.map(g => `<option value="${g.guestId}">${g.name} (${g.guestId})</option>`).join('');
  roomSel.innerHTML  = availableRooms.map(r => `<option value="${r.roomNumber}">${r.roomNumber} – ${r.type} – $${r.pricePerNight}/night</option>`).join('');

  if (!guests.length)       { toast('No guests found. Add a guest first.', 'error'); return; }
  if (!availableRooms.length) { toast('No available rooms right now.', 'error'); return; }
  openModal('modal-new-reservation');
}

// Override the onclick from HTML to use async loader
document.querySelector('[onclick="openModal(\'modal-new-reservation\')"]')
  ?.setAttribute('onclick', 'openNewReservationModal()');

async function submitNewReservation(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const res = await post('/api/reservations', {
      guestId:    f.guestId.value,
      roomNumber: f.roomNumber.value,
      checkIn:    f.checkIn.value,
      checkOut:   f.checkOut.value
    });
    closeModal('modal-new-reservation');
    loadReservations();
    toast(`Reservation ${res.reservationId} created! Total: $${res.totalPrice.toFixed(2)}`, 'success');
  } catch (err) { toast(err.message, 'error'); }
}

function openChangeStatus(id, current) {
  const f = document.getElementById('form-change-status');
  f.reservationId.value = id;
  f.status.value = current;
  openModal('modal-change-status');
}

async function submitChangeStatus(e) {
  e.preventDefault();
  const f = e.target;
  const id = f.reservationId.value;
  try {
    await put(`/api/reservations/${id}/status`, { status: f.status.value });
    closeModal('modal-change-status');
    loadReservations();
    toast('Status updated.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

async function cancelReservation(id) {
  if (!confirm(`Cancel reservation ${id}? The room will be released.`)) return;
  try {
    await del(`/api/reservations/${id}`);
    loadReservations();
    toast('Reservation cancelled.', 'success');
  } catch (err) { toast(err.message, 'error'); }
}

// ══════════════════════════════════════════════
//                  REPORTS
// ══════════════════════════════════════════════

async function loadReport(type) {
  const box = document.getElementById('report-output');
  box.textContent = 'Generating report…';
  try {
    const data = await get(`/api/reports/${type}`);
    box.textContent = data.report;
  } catch (e) {
    box.textContent = 'Error: ' + e.message;
  }
}

// ══════════════════════════════════════════════
//                  NETWORK TAB
// ══════════════════════════════════════════════

async function networkList() {
  const out = document.getElementById('network-output');
  out.textContent += '\n> LIST\n';
  try {
    const data = await get('/api/reservations');
    if (!data.length) { out.textContent += '  (no reservations)\n'; return; }
    data.forEach(r => {
      out.textContent += `  [${r.reservationId}] ${r.guestName} | Room ${r.roomNumber} | ${r.checkIn} → ${r.checkOut} | $${r.totalPrice.toFixed(2)} | ${r.status}\n`;
    });
    out.textContent += '─────────────────────────────────────\n';
    out.scrollTop = out.scrollHeight;
  } catch (e) { out.textContent += 'ERROR: ' + e.message + '\n'; }
}

async function networkFind() {
  const id = prompt('Enter Reservation ID:');
  if (!id) return;
  const out = document.getElementById('network-output');
  out.textContent += `\n> FIND ${id}\n`;
  try {
    const all = await get('/api/reservations');
    const r = all.find(x => x.reservationId === id.trim().toUpperCase());
    if (r) {
      out.textContent += `  Found: ${r.guestName} | Room ${r.roomNumber} | ${r.checkIn} → ${r.checkOut} | ${r.status}\n`;
    } else {
      out.textContent += `  NOT FOUND: ${id}\n`;
    }
    out.textContent += '─────────────────────────────────────\n';
    out.scrollTop = out.scrollHeight;
  } catch (e) { out.textContent += 'ERROR: ' + e.message + '\n'; }
}

function clearNetwork() {
  document.getElementById('network-output').textContent = 'Network console ready…\n';
}

// ══════════════════════════════════════════════
//              MODAL HELPERS
// ══════════════════════════════════════════════

function openModal(id) {
  document.getElementById(id).classList.add('open');
}

function closeModal(id) {
  document.getElementById(id).classList.remove('open');
}

function closeOnBackdrop(event, id) {
  if (event.target === event.currentTarget) closeModal(id);
}

document.addEventListener('keydown', e => {
  if (e.key === 'Escape') {
    document.querySelectorAll('.modal-overlay.open')
      .forEach(m => m.classList.remove('open'));
  }
});

// ══════════════════════════════════════════════
//                TOAST HELPER
// ══════════════════════════════════════════════

let toastTimer;
function toast(msg, type = 'info') {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.className = 'toast show ' + (type === 'error' ? 'error' : type === 'success' ? 'success' : '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.remove('show'), 3500);
}

// ══════════════════════════════════════════════
//              HTTP FETCH HELPERS
// ══════════════════════════════════════════════

async function get(url) {
  const res = await fetch(API + url);
  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: res.statusText }));
    throw new Error(err.error || res.statusText);
  }
  return res.json();
}

async function post(url, body) {
  const res = await fetch(API + url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: res.statusText }));
    throw new Error(err.error || res.statusText);
  }
  return res.json();
}

async function put(url, body) {
  const res = await fetch(API + url, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: res.statusText }));
    throw new Error(err.error || res.statusText);
  }
  return res.json();
}

async function del(url) {
  const res = await fetch(API + url, { method: 'DELETE' });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ error: res.statusText }));
    throw new Error(err.error || res.statusText);
  }
  return res.json();
}
