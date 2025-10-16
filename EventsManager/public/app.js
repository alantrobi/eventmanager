document.addEventListener('DOMContentLoaded', () => {
    const API_BASE = '/api';
    let isAdmin = false;

    // --- DOM Element References ---
    const views = document.querySelectorAll('.view');
    const modalBackdrop = document.getElementById('modal-backdrop');
    const modalBody = document.getElementById('modal-body');
    const homeBtn = document.getElementById('home-btn');
    const adminLoginBtn = document.getElementById('admin-login-btn');
    const adminPanelBtn = document.getElementById('admin-panel-btn');
    const logoutBtn = document.getElementById('logout-btn');
    const setupForm = document.getElementById('setup-form');
    const loginForm = document.getElementById('login-form');
    const createEventForm = document.getElementById('create-event-form');
    const eventsContainer = document.getElementById('events-container');
    const adminEventsContainer = document.getElementById('admin-events-container');

    // --- Core UI Functions ---
    const showView = (viewId) => {
        views.forEach(view => view.classList.add('hidden'));
        document.getElementById(viewId).classList.remove('hidden');
    };

    const updateNav = () => {
        adminLoginBtn.classList.toggle('hidden', isAdmin);
        adminPanelBtn.classList.toggle('hidden', !isAdmin);
        logoutBtn.classList.toggle('hidden', !isAdmin);
    };

    const closeModal = () => modalBackdrop.classList.add('hidden');

    // --- Rendering Functions ---
    const renderEvents = (events, container, forAdmin) => {
        container.innerHTML = events.length ? '' : '<p>No active events found.</p>';
        events.forEach(event => {
            const isFull = event.registrationCount >= event.seatLimit;
            const card = document.createElement('div');
            card.className = 'card';
            
            let sessionsHtml = '';
            if (event.sessions && event.sessions.length > 0) {
                sessionsHtml = `<div class="session-list">${event.sessions.map(s => `<div class="session-item"><strong>${s.title}</strong> (${s.startTime} - ${s.endTime}) - <em>${s.speaker}</em></div>`).join('')}</div>`;
            }

            card.innerHTML = `
                <div class="event-display">
                    <div class="event-header">
                        <div>
                            <h3>${event.title}</h3>
                            <span>Date: ${event.date} | Participants: ${event.registrationCount}/${event.seatLimit}</span>
                        </div>
                        <div class="button-group">
                            ${forAdmin ? `
                                <button class="btn-secondary" onclick="app.showAddSessionForm(${event.eventId})">Add Session</button>
                                <button class="btn-secondary" onclick="app.viewParticipants(${event.eventId})">Participants</button>
                                <button onclick="app.editEventDate(${event.eventId})">Edit Date</button>
                                <button class="btn-danger" onclick="app.cancelEvent(${event.eventId})">Cancel</button>
                            ` : `
                                <button onclick="app.showRegistrationForm(${event.eventId})" ${isFull ? 'disabled' : ''}>${isFull ? 'Full' : 'Register'}</button>
                            `}
                        </div>
                    </div>
                    ${sessionsHtml}
                </div>`;
            container.appendChild(card);
        });
    };

    const getAndRenderEvents = async () => {
        try {
            const res = await fetch(`${API_BASE}/events`,{ cache: 'no-store' });
            if (!res.ok) throw new Error('Failed to fetch');
            const events = await res.json();
            renderEvents(events, eventsContainer, false);
            if (isAdmin) renderEvents(events, adminEventsContainer, true);
        } catch (err) {
            console.error("Failed to fetch events:", err);
            eventsContainer.innerHTML = '<p>Could not load events.</p>';
        }
    };

    // --- Action Handlers ---
    const showRegistrationForm = (eventId) => {
        modalBody.innerHTML = `<h2>Register</h2><form id="reg-form"><input name="name" placeholder="Full Name" required><input name="email" type="email" placeholder="Email" required><input name="collegeId" placeholder="College ID" required><button type="submit">Submit</button></form>`;
        modalBackdrop.classList.remove('hidden');
        document.getElementById('reg-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            const res = await fetch(`${API_BASE}/event/${eventId}/participant`, { method: 'POST', body: new URLSearchParams(new FormData(e.target)) });
            if (res.ok) {
                alert('Success!');
                closeModal();
                getAndRenderEvents();
            } else {
                const err = await res.json();
                alert(`Error: ${err.error}`);
            }
        });
    };
    
    const editEventDate = async (eventId) => {
        const newDate = prompt("Enter new event date (YYYY-MM-DD):");
        if (newDate) {
            await fetch(`${API_BASE}/event/${eventId}`, { method: 'PUT', body: new URLSearchParams({date: newDate}) });
            getAndRenderEvents();
        }
    };

    const cancelEvent = async (eventId) => {
        if (confirm("Cancel this event? This will hide it from public view.")) {
            await fetch(`${API_BASE}/event/${eventId}/cancel`, { method: 'POST' });
            getAndRenderEvents();
        }
    };

    const viewParticipants = async (eventId) => {
        const res = await fetch(`${API_BASE}/event/${eventId}/participants`);
        const participants = await res.json();
        modalBody.innerHTML = `
            <h2>Participants</h2>
            <table id="participants-table">
                <thead>
                    <tr>
                        <th>Name</th>
                        <th>College ID</th>
                        <th>Email</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                    ${participants.map(p => `
                        <tr data-participant-id="${p.id}">
                            <td>${p.name}</td>
                            <td>${p.collegeId || 'N/A'}</td>
                            <td>${p.email}</td>
                            <td>
                                <div class="button-group">
                                    <button onclick="app.editParticipant(this, ${JSON.stringify(p).replace(/"/g, '&quot;')})">Edit</button>
                                    <button class="btn-danger" onclick="app.deleteParticipant(${p.id})">Delete</button>
                                </div>
                            </td>
                        </tr>`).join('')}
                </tbody>
            </table>
            <div class="modal-actions">
                <button class="btn-secondary" onclick="app.closeModal()">Close</button>
            </div>`;
        modalBackdrop.classList.remove('hidden');
    };

    const deleteParticipant = async (participantId) => {
        if (confirm("Delete this participant permanently?")) {
            await fetch(`${API_BASE}/participant/${participantId}`, { method: 'DELETE' });
            closeModal();
            getAndRenderEvents();
        }
    };

    const editParticipant = (btn, participant) => {
        const row = btn.closest('tr');
        const originalHTML = row.innerHTML;
        row.innerHTML = `<td colspan="4"><form class="inline-edit-form" onsubmit="app.saveParticipant(event, ${participant.id})"><input name="name" value="${participant.name}" required><input name="collegeId" value="${participant.collegeId || ''}" required><input name="email" value="${participant.email}" type="email" required><button type="submit">Save</button><button type="button" class="btn-secondary" onclick='this.closest("tr").innerHTML = \`${originalHTML.replace(/`/g, "\\`")}\`;'>Cancel</button></form></td>`;
    };

    const saveParticipant = async (event, participantId) => {
        event.preventDefault();
        await fetch(`${API_BASE}/participant/${participantId}`, { method: 'PUT', body: new URLSearchParams(new FormData(event.target)) });
        closeModal();
        getAndRenderEvents();
    };

    const showAddSessionForm = (eventId) => {
        modalBody.innerHTML = `
            <h2>Add Session</h2>
            <form id="session-form">
                <input name="title" placeholder="Session Title" required>
                <input name="speaker" placeholder="Speaker Name" required>
                <label>Start Time:</label>
                <input name="startTime" type="time" required>
                <label>End Time:</label>
                <input name="endTime" type="time" required>
                <div class="modal-actions">
                    <button type="button" class="btn-secondary" onclick="app.closeModal()">Cancel</button>
                    <button type="submit">Save Session</button>
                </div>
            </form>`;
        modalBackdrop.classList.remove('hidden');
        document.getElementById('session-form').addEventListener('submit', async (e) => {
            e.preventDefault();
            await fetch(`${API_BASE}/event/${eventId}/sessions`, { method: 'POST', body: new URLSearchParams(new FormData(e.target)) });
            closeModal();
            getAndRenderEvents();
        });
    };

    const cleanup = async () => {
        if (confirm("Permanently delete all cancelled events and their registrations? This cannot be undone.")) {
            const res = await fetch(`${API_BASE}/events/cleanup`, { method: 'POST' });
            const { deleted } = await res.json();
            alert(`${deleted} cancelled events were permanently deleted.`);
            getAndRenderEvents();
        }
    };

    // --- App Initialization ---
    const init = async () => {
        window.app = { showRegistrationForm, viewParticipants, editEventDate, cancelEvent, deleteParticipant, editParticipant, saveParticipant, showAddSessionForm, closeModal };
        isAdmin = sessionStorage.getItem('isAdmin') === 'true';
        updateNav();
        try {
            const res = await fetch(`${API_BASE}/hasPasscode`);
            const { hasPasscode } = await res.json();
            if (!hasPasscode) {
                showView('setup-view');
            } else {
                showView(isAdmin ? 'admin-panel-view' : 'events-list-view');
                getAndRenderEvents();
            }
        } catch (e) {
            document.getElementById('app-root').innerHTML = '<h2>Error: Could not connect to backend. Please ensure the Java server is running.</h2>';
        }
    };

    // --- Bind Event Listeners ---
    homeBtn.addEventListener('click', () => { showView('events-list-view'); getAndRenderEvents(); });
    adminLoginBtn.addEventListener('click', () => showView('login-view'));
    adminPanelBtn.addEventListener('click', () => { showView('admin-panel-view'); getAndRenderEvents(); });
    logoutBtn.addEventListener('click', () => { isAdmin = false; sessionStorage.clear(); updateNav(); showView('events-list-view'); });
    setupForm.addEventListener('submit', async (e) => { e.preventDefault(); await fetch(`${API_BASE}/setPasscode`, {method: 'POST', body: new URLSearchParams(new FormData(e.target))}); location.reload(); });
    loginForm.addEventListener('submit', async (e) => { e.preventDefault(); const res = await fetch(`${API_BASE}/verifyPasscode`, {method: 'POST', body: new URLSearchParams(new FormData(e.target))}); const { verified } = await res.json(); if (verified) { isAdmin = true; sessionStorage.setItem('isAdmin', 'true'); updateNav(); showView('admin-panel-view'); getAndRenderEvents(); } else { alert('Incorrect passcode.'); } });
    createEventForm.addEventListener('submit', async (e) => { e.preventDefault(); await fetch(`${API_BASE}/events`, { method: 'POST', body: new URLSearchParams(new FormData(e.target))}); createEventForm.reset(); createEventForm.classList.add('hidden'); getAndRenderEvents(); });
    document.getElementById('modal-close-btn').addEventListener('click', closeModal);
    document.getElementById('cleanup-btn').addEventListener('click', cleanup);
    document.getElementById('show-create-event-form-btn').addEventListener('click', () => createEventForm.classList.toggle('hidden'));
    
    init();
});