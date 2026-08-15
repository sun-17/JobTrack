// JobTrack Frontend Application Logic
const API_BASE = '/api';

// Active Session Counter to prevent in-flight API responses from populating stale data after logout
let activeSessionId = 0;
let isLoggingOut = false;

// Debug logging helper function
function logDebug(funcName, stage = 'CALL') {
    const isAfterLogout = isLoggingOut ? 'AFTER_LOGOUT' : 'BEFORE_LOGOUT';
    console.log(`[DEBUG_INSTRUMENT] Function: ${funcName} | Stage: ${stage} | State: ${isAfterLogout} | UserID: ${state.user?.id || 'null'} | AppsCount: ${state.applications?.length || 0} | NotifsCount: ${state.notifications?.length || 0} | SessionID: ${activeSessionId}`);
}

function logDOMAssignment(elementId, value) {
    const isAfterLogout = isLoggingOut ? 'AFTER_LOGOUT' : 'BEFORE_LOGOUT';
    console.log(`[DEBUG_DOM_ASSIGN] Element: #${elementId} = "${value}" | State: ${isAfterLogout} | UserID: ${state.user?.id || 'null'} | SessionID: ${activeSessionId}`);
}

// Application State
let state = {
    user: null,
    applications: [],
    searchResults: [],
    notifications: [],
    currentFilter: 'ALL',
    activeTab: 'dashboard-tab'
};

// DOM Content Loaded Initializer
document.addEventListener('DOMContentLoaded', () => {
    initNavigation();
    initEventListeners();
    checkCurrentUser();
    checkUrlResetToken();
    performJobSearch('Java', 'Mumbai');
});

// Check if user clicked email reset link with ?token=XYZ
function checkUrlResetToken() {
    const urlParams = new URLSearchParams(window.location.search);
    const token = urlParams.get('token');
    if (token) {
        document.getElementById('reset-token').value = token;
        openAuthModal();
        switchAuthTab('reset');
    }
}

// Authentication State Check
async function checkCurrentUser() {
    logDebug('checkCurrentUser', 'ENTER');
    const currentSession = activeSessionId;
    try {
        const response = await fetch(`${API_BASE}/auth/me`);
        if (currentSession !== activeSessionId) return;

        if (response.ok) {
            const userData = await response.json();
            if (currentSession !== activeSessionId) return;

            state.user = userData;
            logDebug('checkCurrentUser', 'USER_SET');
            updateAuthUI();
            loadApplications();
            loadNotifications();
        } else {
            if (currentSession !== activeSessionId) return;
            clearUserState();
        }
    } catch (e) {
        console.warn('Auth check error:', e);
        if (currentSession === activeSessionId) {
            clearUserState();
        }
    }
}

// Clear all user-bound state, DOM elements, dashboard counters, badges, and storage on logout or unauthenticated session
function clearUserState() {
    logDebug('clearUserState', 'ENTER');
    activeSessionId++;

    state.user = null;
    state.applications = [];
    state.notifications = [];

    // Direct hard-reset of all dashboard statistic counters
    const statTotal = document.getElementById('stat-total');
    if (statTotal) { statTotal.textContent = '0'; logDOMAssignment('stat-total', '0'); }
    
    const statApplied = document.getElementById('stat-applied');
    if (statApplied) { statApplied.textContent = '0'; logDOMAssignment('stat-applied', '0'); }

    const statInterviewing = document.getElementById('stat-interviewing');
    if (statInterviewing) { statInterviewing.textContent = '0'; logDOMAssignment('stat-interviewing', '0'); }

    const statOffer = document.getElementById('stat-offer');
    if (statOffer) { statOffer.textContent = '0'; logDOMAssignment('stat-offer', '0'); }

    const appCountBadge = document.getElementById('app-count-badge');
    if (appCountBadge) { appCountBadge.textContent = '0'; logDOMAssignment('app-count-badge', '0'); }

    // Direct hard-reset of notification bell & count badge
    const notifCountBadge = document.getElementById('notif-count-badge');
    if (notifCountBadge) {
        notifCountBadge.textContent = '0';
        notifCountBadge.style.display = 'none';
        logDOMAssignment('notif-count-badge', '0');
    }

    const notifList = document.getElementById('notif-list');
    if (notifList) {
        notifList.innerHTML = `<p style="text-align: center; color: var(--text-muted); padding: 1.5rem;">No reminders yet.</p>`;
    }

    // Direct hard-reset of Recent Applications table
    const recentAppsTbody = document.getElementById('recent-apps-tbody');
    if (recentAppsTbody) {
        recentAppsTbody.innerHTML = `<tr><td colspan="6" style="text-align: center; color: var(--text-muted); padding: 2rem;">No applications saved yet. Click "Add Application" or search jobs to begin!</td></tr>`;
    }

    // Direct hard-reset of Applications grid
    const appsGrid = document.getElementById('applications-grid');
    if (appsGrid) {
        appsGrid.innerHTML = `<div style="grid-column: 1/-1; text-align: center; color: var(--text-muted); padding: 3rem; background: var(--bg-card); border-radius: var(--radius-md); border: 1px solid var(--border-color);">
            <i class="fa-solid fa-folder-open fa-3x" style="margin-bottom: 1rem; color: var(--text-dim);"></i>
            <p>No applications found. Please login to view your application tracking board.</p>
        </div>`;
    }

    // Clear form inputs
    const loginForm = document.getElementById('login-form');
    if (loginForm) loginForm.reset();
    const signupForm = document.getElementById('signup-form');
    if (signupForm) signupForm.reset();

    // Clear browser storage
    try {
        localStorage.clear();
        sessionStorage.clear();
    } catch (e) {
        console.warn('Storage clear error:', e);
    }

    // Update Header & Auth UI
    updateAuthUI();

    // Reset & Hide Notification Popover
    const notifPopover = document.getElementById('notif-popover');
    if (notifPopover) notifPopover.classList.remove('active');

    // Close open modals
    closeModal();
    closeAIPlanModal();
}

function updateAuthUI() {
    logDebug('updateAuthUI', 'ENTER');
    const authActions = document.getElementById('auth-actions');
    const userWidget = document.getElementById('user-profile-widget');
    const userNameDisplay = document.getElementById('user-name-display');

    if (state.user) {
        if (authActions) authActions.style.display = 'none';
        if (userWidget) userWidget.style.display = 'flex';
        if (userNameDisplay) userNameDisplay.textContent = `Hi, ${state.user.name.split(' ')[0]}`;
    } else {
        if (authActions) authActions.style.display = 'block';
        if (userWidget) userWidget.style.display = 'none';
    }
}

// Navigation Handling
function initNavigation() {
    const navButtons = document.querySelectorAll('.nav-btn');
    navButtons.forEach(btn => {
        btn.addEventListener('click', (e) => {
            const targetTab = btn.getAttribute('data-tab');
            if (targetTab) switchTab(targetTab);
        });
    });

    // Dashboard quick action buttons
    document.getElementById('dash-search-btn')?.addEventListener('click', () => switchTab('search-tab'));
    document.getElementById('dash-add-btn')?.addEventListener('click', () => openAddModal());
    document.getElementById('view-all-apps-link')?.addEventListener('click', () => switchTab('applications-tab'));
    document.getElementById('apps-add-btn')?.addEventListener('click', () => openAddModal());
    document.getElementById('open-add-modal-btn')?.addEventListener('click', () => openAddModal());
}

function switchTab(tabId) {
    logDebug('switchTab', `Tab: ${tabId}`);
    state.activeTab = tabId;
    
    document.querySelectorAll('.nav-btn').forEach(btn => {
        if (btn.getAttribute('data-tab') === tabId) {
            btn.classList.add('active');
        } else {
            btn.classList.remove('active');
        }
    });

    document.querySelectorAll('.tab-content').forEach(tab => {
        if (tab.id === tabId) {
            tab.classList.add('active');
        } else {
            tab.classList.remove('active');
        }
    });

    if (state.user && (tabId === 'dashboard-tab' || tabId === 'applications-tab')) {
        loadApplications();
    }
}

// Event Listeners Initializer
function initEventListeners() {
    // Search Form Submit
    const searchForm = document.getElementById('job-search-form');
    if (searchForm) {
        searchForm.addEventListener('submit', (e) => {
            e.preventDefault();
            const keywords = document.getElementById('search-keywords').value;
            const location = document.getElementById('search-location').value;
            performJobSearch(keywords, location);
        });
    }

    // Quick Search Tag Buttons
    document.querySelectorAll('.quick-tag-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            const query = btn.getAttribute('data-query');
            document.getElementById('search-keywords').value = query;
            performJobSearch(query, document.getElementById('search-location').value);
        });
    });

    // Status Filter Pills in Applications Tab
    document.querySelectorAll('#status-filter-pills .pill-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            document.querySelectorAll('#status-filter-pills .pill-btn').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');
            state.currentFilter = btn.getAttribute('data-filter');
            renderApplications();
        });
    });

    // Modal Close handlers
    document.getElementById('close-modal-btn')?.addEventListener('click', closeModal);
    document.getElementById('cancel-modal-btn')?.addEventListener('click', closeModal);
    document.getElementById('app-modal')?.addEventListener('click', (e) => {
        if (e.target.id === 'app-modal') closeModal();
    });

    // Application Form Submit
    document.getElementById('app-form')?.addEventListener('submit', handleFormSubmit);

    // Auth Modal Handlers
    document.getElementById('open-auth-btn')?.addEventListener('click', openAuthModal);
    document.getElementById('close-auth-modal-btn')?.addEventListener('click', closeAuthModal);
    document.getElementById('auth-modal')?.addEventListener('click', (e) => {
        if (e.target.id === 'auth-modal') closeAuthModal();
    });

    document.getElementById('tab-login-btn')?.addEventListener('click', () => switchAuthTab('login'));
    document.getElementById('tab-signup-btn')?.addEventListener('click', () => switchAuthTab('signup'));

    document.getElementById('login-form')?.addEventListener('submit', handleLoginSubmit);
    document.getElementById('signup-form')?.addEventListener('submit', handleSignupSubmit);
    document.getElementById('forgot-form')?.addEventListener('submit', handleForgotPasswordSubmit);
    document.getElementById('reset-form')?.addEventListener('submit', handleResetPasswordSubmit);
    document.getElementById('logout-btn')?.addEventListener('click', handleLogout);
    document.getElementById('link-forgot-pass')?.addEventListener('click', () => switchAuthTab('forgot'));
    document.getElementById('back-to-login-btn')?.addEventListener('click', () => switchAuthTab('login'));

    // Notification Handlers
    const notifBtn = document.getElementById('nav-notif-btn');
    const notifPopover = document.getElementById('notif-popover');

    notifBtn?.addEventListener('click', (e) => {
        e.stopPropagation();
        notifPopover?.classList.toggle('active');
        if (notifPopover?.classList.contains('active')) {
            loadNotifications();
        }
    });

    document.addEventListener('click', (e) => {
        if (notifPopover && !notifPopover.contains(e.target) && e.target !== notifBtn) {
            notifPopover.classList.remove('active');
        }
    });

    document.getElementById('mark-all-read-btn')?.addEventListener('click', handleMarkAllRead);
}

// --- NOTIFICATION LOGIC ---
async function loadNotifications() {
    logDebug('loadNotifications', 'ENTER');
    if (!state.user) {
        state.notifications = [];
        renderNotifications();
        updateUnreadCountBadge();
        return;
    }

    const currentSession = activeSessionId;

    try {
        const res = await fetch(`${API_BASE}/notifications`);
        if (res.status === 401) {
            clearUserState();
            return;
        }
        if (!res.ok) return;

        const data = await res.json();
        if (!state.user || currentSession !== activeSessionId) return;

        state.notifications = data;
        renderNotifications();
        updateUnreadCountBadge();
    } catch (e) {
        console.error('Error loading notifications:', e);
    }
}

function renderNotifications() {
    logDebug('renderNotifications', 'ENTER');
    const list = document.getElementById('notif-list');
    if (!list) return;

    if (!state.user || !state.notifications || state.notifications.length === 0) {
        list.innerHTML = `<p style="text-align: center; color: var(--text-muted); padding: 1.5rem;">No reminders yet.</p>`;
        return;
    }

    list.innerHTML = state.notifications.map(n => `
        <div class="notif-item ${!n.read ? 'unread' : ''}" onclick="markNotificationRead(${n.id})">
            <div class="notif-item-title">${escapeHtml(n.title)}</div>
            <div class="notif-item-msg">${escapeHtml(n.message)}</div>
            <div class="notif-item-date">${n.eventDate ? 'Date: ' + n.eventDate : ''} ${!n.read ? '• <strong style="color:var(--primary);">Unread</strong>' : ''}</div>
        </div>
    `).join('');
}

function updateUnreadCountBadge() {
    logDebug('updateUnreadCountBadge', 'ENTER');
    const badge = document.getElementById('notif-count-badge');
    if (!badge) return;

    if (!state.user) {
        badge.style.display = 'none';
        badge.textContent = '0';
        logDOMAssignment('notif-count-badge', '0');
        return;
    }

    const unread = state.notifications.filter(n => !n.read).length;
    if (unread > 0) {
        badge.textContent = unread;
        badge.style.display = 'inline-block';
        logDOMAssignment('notif-count-badge', unread.toString());
    } else {
        badge.style.display = 'none';
        badge.textContent = '0';
        logDOMAssignment('notif-count-badge', '0');
    }
}

async function markNotificationRead(id) {
    try {
        await fetch(`${API_BASE}/notifications/${id}/read`, { method: 'PUT' });
        loadNotifications();
    } catch (e) {
        console.error('Error marking read:', e);
    }
}

async function handleMarkAllRead() {
    try {
        await fetch(`${API_BASE}/notifications/read-all`, { method: 'PUT' });
        loadNotifications();
        showToast('All notifications marked as read', 'success');
    } catch (e) {
        console.error('Error marking all read:', e);
    }
}

// --- AUTH HANDLERS ---
function openAuthModal() {
    document.getElementById('auth-modal')?.classList.add('active');
}

function closeAuthModal() {
    document.getElementById('auth-modal')?.classList.remove('active');
}

function switchAuthTab(tab) {
    const loginForm = document.getElementById('login-form');
    const signupForm = document.getElementById('signup-form');
    const forgotForm = document.getElementById('forgot-form');
    const resetForm = document.getElementById('reset-form');
    const loginBtn = document.getElementById('tab-login-btn');
    const signupBtn = document.getElementById('tab-signup-btn');
    const title = document.getElementById('auth-modal-title');

    loginForm.style.display = 'none';
    signupForm.style.display = 'none';
    forgotForm.style.display = 'none';
    resetForm.style.display = 'none';

    if (tab === 'login') {
        loginForm.style.display = 'block';
        loginBtn.classList.add('active');
        signupBtn.classList.remove('active');
        title.innerHTML = `<i class="fa-solid fa-user"></i> Account Login`;
    } else if (tab === 'signup') {
        signupForm.style.display = 'block';
        loginBtn.classList.remove('active');
        signupBtn.classList.add('active');
        title.innerHTML = `<i class="fa-solid fa-user-plus"></i> Create Account`;
    } else if (tab === 'forgot') {
        forgotForm.style.display = 'block';
        loginBtn.classList.remove('active');
        signupBtn.classList.remove('active');
        title.innerHTML = `<i class="fa-solid fa-key"></i> Forgot Password`;
    } else if (tab === 'reset') {
        resetForm.style.display = 'block';
        loginBtn.classList.remove('active');
        signupBtn.classList.remove('active');
        title.innerHTML = `<i class="fa-solid fa-shield-halved"></i> Reset Password`;
    }
}

async function handleForgotPasswordSubmit(e) {
    e.preventDefault();
    const email = document.getElementById('forgot-email').value;

    try {
        const response = await fetch(`${API_BASE}/auth/forgot-password`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email })
        });

        const data = await response.json();
        showToast(data.message || 'Password reset link generated.', 'info');
    } catch (err) {
        showToast('Failed to request password reset', 'error');
    }
}

async function handleResetPasswordSubmit(e) {
    e.preventDefault();
    const token = document.getElementById('reset-token').value;
    const newPassword = document.getElementById('reset-new-password').value;
    const confirmPassword = document.getElementById('reset-confirm-password').value;

    if (!token) {
        showToast('Reset token missing or invalid link', 'error');
        return;
    }

    if (newPassword.length < 6) {
        showToast('Password must be at least 6 characters long', 'error');
        return;
    }

    if (newPassword !== confirmPassword) {
        showToast('New password and confirmation password do not match', 'error');
        return;
    }

    try {
        const response = await fetch(`${API_BASE}/auth/reset-password`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ token, newPassword })
        });

        const data = await response.json();
        if (response.ok) {
            showToast(data.message, 'success');
            document.getElementById('reset-new-password').value = '';
            document.getElementById('reset-confirm-password').value = '';
            switchAuthTab('login');
        } else {
            showToast(data.error || 'Reset failed', 'error');
        }
    } catch (err) {
        showToast('Error resetting password', 'error');
    }
}

// --- AI PREPARATION PLANNER LOGIC ---
let activeAppIdForAI = null;

function openAIPlanModal(appId) {
    activeAppIdForAI = appId;
    const modal = document.getElementById('ai-plan-modal');
    const modalBody = document.getElementById('ai-plan-modal-body');
    const title = document.getElementById('ai-plan-modal-title');
    
    const app = state.applications.find(a => a.id === appId);
    if (app) {
        title.innerHTML = `<i class="fa-solid fa-wand-magic-sparkles" style="color: var(--primary);"></i> AI Prep Plan: ${escapeHtml(app.company)} (${escapeHtml(app.title)})`;
    }

    modalBody.innerHTML = `
        <div style="text-align: center; padding: 3rem;">
            <i class="fa-solid fa-circle-notch fa-spin fa-2x" style="color: var(--primary);"></i>
            <p style="margin-top: 1rem; color: var(--text-muted);">Loading preparation roadmap...</p>
        </div>
    `;

    modal.classList.add('active');
    fetchAIPlan(appId);
}

function closeAIPlanModal() {
    document.getElementById('ai-plan-modal')?.classList.remove('active');
}

document.getElementById('close-ai-plan-modal-btn')?.addEventListener('click', closeAIPlanModal);

async function fetchAIPlan(appId) {
    const modalBody = document.getElementById('ai-plan-modal-body');
    try {
        const response = await fetch(`${API_BASE}/applications/${appId}/prep-plan`);
        if (response.ok) {
            const data = await response.json();
            renderAIPlan(data);
        } else {
            renderAIGeneratePrompt(appId);
        }
    } catch (e) {
        renderAIGeneratePrompt(appId);
    }
}

function renderAIGeneratePrompt(appId) {
    const modalBody = document.getElementById('ai-plan-modal-body');
    const app = state.applications.find(a => a.id === appId);

    modalBody.innerHTML = `
        <div style="text-align: center; padding: 2rem 1rem;">
            <div style="width: 70px; height: 70px; background: rgba(99, 102, 241, 0.1); border-radius: 50%; display: flex; align-items: center; justify-content: center; margin: 0 auto 1.5rem;">
                <i class="fa-solid fa-wand-magic-sparkles fa-2x" style="color: var(--primary);"></i>
            </div>
            <h3 style="margin-bottom: 0.5rem; font-size: 1.25rem;">Generate Personalized AI Prep Roadmap</h3>
            <p style="color: var(--text-muted); max-width: 500px; margin: 0 auto 1.5rem; font-size: 0.9rem;">
                Google Gemini 2.5 Flash will analyze <strong>${escapeHtml(app?.company || 'Company')}</strong> (${escapeHtml(app?.title || 'Role')}), assessment dates, and requirements to generate a day-by-day practice roadmap.
            </p>
            <button class="btn btn-primary" style="padding: 0.75rem 2rem; font-size: 1rem; background: linear-gradient(135deg, #6366f1, #8b5cf6);" onclick="generateAIPlan(${appId})">
                <i class="fa-solid fa-bolt"></i> Generate Plan with Gemini 2.5 Flash
            </button>
        </div>
    `;
}

async function generateAIPlan(appId) {
    const modalBody = document.getElementById('ai-plan-modal-body');
    modalBody.innerHTML = `
        <div style="text-align: center; padding: 4rem 1rem;">
            <i class="fa-solid fa-brain fa-spin fa-3x" style="color: var(--primary); margin-bottom: 1.5rem;"></i>
            <h4 style="margin-bottom: 0.5rem;">Analyzing Placement Requirements...</h4>
            <p style="color: var(--text-muted); font-size: 0.9rem;">Gemini 2.5 Flash is building your structured day-by-day preparation schedule.</p>
        </div>
    `;

    try {
        const response = await fetch(`${API_BASE}/applications/${appId}/prep-plan/generate`, {
            method: 'POST'
        });

        if (!response.ok) throw new Error('Failed to generate AI plan');

        const data = await response.json();
        showToast('AI Preparation Roadmap generated!', 'success');
        renderAIPlan(data);
    } catch (e) {
        console.error('Error generating AI plan:', e);
        showToast('Error generating AI plan', 'error');
        renderAIGeneratePrompt(appId);
    }
}

function renderAIPlan(data) {
    const modalBody = document.getElementById('ai-plan-modal-body');

    let focusAreas = [];
    try {
        focusAreas = JSON.parse(data.focusAreasJson || '[]');
    } catch (e) {}

    const tasksByDay = {};
    (data.tasks || []).forEach(task => {
        if (!tasksByDay[task.dayNumber]) tasksByDay[task.dayNumber] = [];
        tasksByDay[task.dayNumber].push(task);
    });

    const days = Object.keys(tasksByDay).map(Number).sort((a, b) => a - b);

    modalBody.innerHTML = `
        <div style="margin-bottom: 1.5rem; background: var(--card-bg); padding: 1.25rem; border-radius: 12px; border: 1px solid var(--border-color);">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem;">
                <span style="font-size: 0.85rem; text-transform: uppercase; letter-spacing: 0.5px; color: var(--primary); font-weight: 600;">
                    <i class="fa-solid fa-compass"></i> Strategy Overview
                </span>
                <button class="btn btn-secondary" style="padding: 0.3rem 0.6rem; font-size: 0.75rem;" onclick="generateAIPlan(${data.applicationId})">
                    <i class="fa-solid fa-rotate"></i> Regenerate Plan
                </button>
            </div>
            <p style="font-size: 0.9rem; color: var(--text-color); margin-bottom: 1rem; line-height: 1.5;">${escapeHtml(data.summary)}</p>

            <div style="display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 1rem;">
                ${focusAreas.map(area => `<span class="tag-pill" style="background: rgba(99, 102, 241, 0.15); color: #818cf8;"><i class="fa-solid fa-bullseye"></i> ${escapeHtml(area)}</span>`).join('')}
            </div>

            <!-- Progress Bar -->
            <div>
                <div style="display: flex; justify-content: space-between; font-size: 0.8rem; margin-bottom: 0.4rem; color: var(--text-muted);">
                    <span>Preparation Progress</span>
                    <strong style="color: var(--primary);">${data.completedTasks} / ${data.totalTasks} Tasks Completed (${data.percentComplete}%)</strong>
                </div>
                <div style="width: 100%; height: 8px; background: rgba(255,255,255,0.08); border-radius: 4px; overflow: hidden;">
                    <div style="width: ${data.percentComplete}%; height: 100%; background: linear-gradient(90deg, #6366f1, #10b981); transition: width 0.3s ease;"></div>
                </div>
            </div>
        </div>

        <h4 style="margin-bottom: 1rem; font-size: 1rem; display: flex; align-items: center; gap: 0.5rem;">
            <i class="fa-solid fa-calendar-days" style="color: var(--primary);"></i> Daily Roadmap & Checklist
        </h4>

        <div style="display: flex; flex-direction: column; gap: 1rem;">
            ${days.map(dayNum => `
                <div style="background: var(--bg-dark); border: 1px solid var(--border-color); border-radius: 10px; padding: 1rem;">
                    <div style="font-weight: 600; font-size: 0.9rem; color: var(--primary); margin-bottom: 0.75rem; border-bottom: 1px solid var(--border-color); padding-bottom: 0.4rem;">
                        <i class="fa-solid fa-flag"></i> Day ${dayNum} Schedule
                    </div>
                    <div style="display: flex; flex-direction: column; gap: 0.5rem;">
                        ${tasksByDay[dayNum].map(task => `
                            <label style="display: flex; align-items: flex-start; gap: 0.75rem; padding: 0.5rem; border-radius: 6px; cursor: pointer; background: rgba(255,255,255,0.02);" class="task-checkbox-row">
                                <input type="checkbox" ${task.completed ? 'checked' : ''} onchange="togglePrepTask(${task.id}, ${data.applicationId})" style="margin-top: 0.25rem; accent-color: var(--primary);">
                                <div style="flex: 1; text-decoration: ${task.completed ? 'line-through' : 'none'}; opacity: ${task.completed ? '0.6' : '1'};">
                                    <span style="font-size: 0.85rem; color: var(--text-color);">${escapeHtml(task.title)}</span>
                                    <div style="display: flex; gap: 0.4rem; margin-top: 0.25rem;">
                                        <span class="tag-pill" style="font-size: 0.65rem; padding: 0.1rem 0.4rem;">${task.category}</span>
                                        <span class="tag-pill" style="font-size: 0.65rem; padding: 0.1rem 0.4rem; background: ${task.priority === 'HIGH' ? 'rgba(239,68,68,0.2)' : 'rgba(234,179,8,0.2)'}; color: ${task.priority === 'HIGH' ? '#f87171' : '#facc15'};">${task.priority}</span>
                                    </div>
                                </div>
                            </label>
                        `).join('')}
                    </div>
                </div>
            `).join('')}
        </div>
    `;
}

async function togglePrepTask(taskId, appId) {
    try {
        const response = await fetch(`${API_BASE}/prep-tasks/${taskId}/toggle`, { method: 'PUT' });
        if (response.ok) {
            fetchAIPlan(appId);
        }
    } catch (e) {
        console.error('Error toggling prep task:', e);
    }
}

async function handleLoginSubmit(e) {
    e.preventDefault();
    const email = document.getElementById('login-email').value;
    const password = document.getElementById('login-password').value;

    try {
        const response = await fetch(`${API_BASE}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });

        const data = await response.json();
        if (response.ok) {
            isLoggingOut = false;
            activeSessionId++;
            state.user = data;
            logDebug('handleLoginSubmit', 'SUCCESS');
            updateAuthUI();
            closeAuthModal();
            showToast(`Welcome back, ${state.user.name}!`, 'success');
            loadApplications();
            loadNotifications();
        } else {
            showToast(data.error || 'Login failed', 'error');
        }
    } catch (err) {
        showToast('Connection error during login', 'error');
    }
}

async function handleSignupSubmit(e) {
    e.preventDefault();
    const name = document.getElementById('signup-name').value;
    const email = document.getElementById('signup-email').value;
    const password = document.getElementById('signup-password').value;
    const confirmPassword = document.getElementById('signup-confirm-password')?.value || '';

    if (password.length < 6) {
        showToast('Password must be at least 6 characters long', 'error');
        return;
    }

    if (password !== confirmPassword) {
        showToast('Password and Confirm Password do not match', 'error');
        return;
    }

    try {
        const response = await fetch(`${API_BASE}/auth/signup`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password })
        });

        const data = await response.json();
        if (response.ok) {
            isLoggingOut = false;
            activeSessionId++;
            state.user = data;
            logDebug('handleSignupSubmit', 'SUCCESS');
            updateAuthUI();
            closeAuthModal();
            showToast(`Account created! Welcome, ${state.user.name}!`, 'success');
            loadApplications();
            loadNotifications();
        } else {
            showToast(data.error || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Connection error during registration', 'error');
    }
}

async function handleLogout() {
    logDebug('handleLogout', 'ENTER');
    isLoggingOut = true;
    try {
        await fetch(`${API_BASE}/auth/logout`, { method: 'POST' });
    } catch (e) {
        console.error('Logout error:', e);
    } finally {
        clearUserState();
        showToast('Logged out successfully', 'info');
        openAuthModal();
        switchAuthTab('login');
    }
}

// --- API CALLS & CRUD ---
async function loadApplications() {
    logDebug('loadApplications', 'ENTER');
    if (!state.user) {
        state.applications = [];
        updateDashboardStats();
        renderRecentApplicationsTable();
        renderApplications();
        return;
    }

    const currentSession = activeSessionId;

    try {
        const response = await fetch(`${API_BASE}/applications`);
        if (response.status === 401) {
            clearUserState();
            return;
        }
        if (!response.ok) throw new Error('Failed to fetch applications');
        
        const data = await response.json();

        // Check if user logged out or session changed while request was in-flight
        if (!state.user || currentSession !== activeSessionId) return;

        state.applications = data;
        logDebug('loadApplications', 'DATA_LOADED');
        updateDashboardStats();
        renderRecentApplicationsTable();
        renderApplications();
    } catch (error) {
        console.error('Error loading applications:', error);
    }
}

async function performJobSearch(keywords, location) {
    const grid = document.getElementById('job-results-grid');
    const countText = document.getElementById('results-count-text');
    
    if (grid) {
        grid.innerHTML = `<div class="loading-box" style="grid-column: 1/-1; text-align: center; padding: 3rem;">
            <i class="fa-solid fa-circle-notch fa-spin fa-2x" style="color: var(--primary);"></i>
            <p style="margin-top: 1rem; color: var(--text-muted);">Searching live Adzuna job listings...</p>
        </div>`;
    }

    try {
        const url = `${API_BASE}/jobs/search?keywords=${encodeURIComponent(keywords || '')}&location=${encodeURIComponent(location || '')}`;
        const response = await fetch(url);
        if (!response.ok) throw new Error('Failed to fetch job search results');

        const data = await response.json();
        
        if (data.errorMessage) {
            if (grid) {
                grid.innerHTML = `<div style="grid-column: 1/-1; text-align: center; background: var(--bg-card); border: 1px solid var(--warning); border-radius: var(--radius-md); padding: 2.5rem;">
                    <i class="fa-solid fa-triangle-exclamation fa-3x" style="color: var(--warning); margin-bottom: 1rem;"></i>
                    <h3 style="margin-bottom: 0.5rem;">Adzuna API Configuration Required</h3>
                    <p style="color: var(--text-muted); max-width: 600px; margin: 0 auto 1.5rem;">${escapeHtml(data.errorMessage)}</p>
                </div>`;
            }
            if (countText) {
                countText.innerHTML = `<span style="color: var(--warning);">Adzuna API Credentials Required</span>`;
            }
            return;
        }

        state.searchResults = data.jobs || [];

        if (countText) {
            countText.innerHTML = `Found <strong>${data.count || 0}</strong> jobs for "<strong>${escapeHtml(data.keywords)}</strong>" in "<strong>${escapeHtml(data.location || 'India')}</strong>"`;
        }

        renderJobSearchResults();
    } catch (error) {
        console.error('Search error:', error);
        if (grid) {
            grid.innerHTML = `<p style="grid-column: 1/-1; color: var(--danger); text-align: center;">Failed to load job listings. Please check backend connection.</p>`;
        }
    }
}

async function saveJobApplication(applicationData) {
    try {
        const response = await fetch(`${API_BASE}/applications`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(applicationData)
        });

        if (!response.ok) throw new Error('Failed to save application');
        
        const savedObj = await response.json();
        showToast(`Saved "${savedObj.title}" to My Applications!`, 'success');
        loadApplications();
        loadNotifications();
        closeModal();
    } catch (error) {
        console.error('Error saving job application:', error);
        showToast('Failed to save job application', 'error');
    }
}

async function updateApplicationStatus(id, newStatus) {
    try {
        const response = await fetch(`${API_BASE}/applications/${id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: newStatus })
        });

        if (!response.ok) throw new Error('Failed to update status');
        
        showToast('Application status updated!', 'success');
        loadApplications();
        loadNotifications();
    } catch (error) {
        console.error('Error updating status:', error);
        showToast('Failed to update status', 'error');
    }
}

async function deleteApplication(id) {
    if (!confirm('Are you sure you want to delete this job application?')) return;

    try {
        const response = await fetch(`${API_BASE}/applications/${id}`, {
            method: 'DELETE'
        });

        if (!response.ok) throw new Error('Failed to delete application');
        
        showToast('Application deleted', 'info');
        loadApplications();
    } catch (error) {
        console.error('Error deleting application:', error);
        showToast('Failed to delete application', 'error');
    }
}

// --- UI RENDER FUNCTIONS ---
function updateDashboardStats() {
    logDebug('updateDashboardStats', 'ENTER');
    const apps = state.user ? state.applications : [];
    
    const statTotal = document.getElementById('stat-total');
    const appCountBadge = document.getElementById('app-count-badge');
    const statApplied = document.getElementById('stat-applied');
    const statInterviewing = document.getElementById('stat-interviewing');
    const statOffer = document.getElementById('stat-offer');

    if (statTotal) { statTotal.textContent = apps.length; logDOMAssignment('stat-total', apps.length.toString()); }
    if (appCountBadge) { appCountBadge.textContent = apps.length; logDOMAssignment('app-count-badge', apps.length.toString()); }

    const applied = apps.filter(a => a.status === 'APPLIED').length;
    const interviewing = apps.filter(a => a.status === 'INTERVIEWING').length;
    const offer = apps.filter(a => a.status === 'OFFER').length;

    if (statApplied) { statApplied.textContent = applied; logDOMAssignment('stat-applied', applied.toString()); }
    if (statInterviewing) { statInterviewing.textContent = interviewing; logDOMAssignment('stat-interviewing', interviewing.toString()); }
    if (statOffer) { statOffer.textContent = offer; logDOMAssignment('stat-offer', offer.toString()); }
}

function renderRecentApplicationsTable() {
    logDebug('renderRecentApplicationsTable', 'ENTER');
    const tbody = document.getElementById('recent-apps-tbody');
    if (!tbody) return;

    if (!state.user || state.applications.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align: center; color: var(--text-muted); padding: 2rem;">No applications saved yet. Click "Add Application" or search jobs to begin!</td></tr>`;
        return;
    }

    const recent = state.applications.slice(-5).reverse();
    tbody.innerHTML = recent.map(app => `
        <tr>
            <td><strong>${escapeHtml(app.company)}</strong></td>
            <td>${escapeHtml(app.title)}</td>
            <td>${escapeHtml(app.location || 'N/A')}</td>
            <td><span class="status-badge badge-${app.status.toLowerCase()}">${app.status}</span></td>
            <td>${app.salary ? '₹' + app.salary.toLocaleString('en-IN') : 'N/A'}</td>
            <td>
                <button class="btn btn-secondary" style="padding: 0.3rem 0.6rem; font-size: 0.8rem;" onclick="openEditModal(${app.id})">
                    <i class="fa-solid fa-pen"></i> Edit
                </button>
            </td>
        </tr>
    `).join('');
}

function renderJobSearchResults() {
    const grid = document.getElementById('job-results-grid');
    if (!grid) return;

    if (state.searchResults.length === 0) {
        grid.innerHTML = `<p style="grid-column: 1/-1; text-align: center; color: var(--text-muted); padding: 2rem;">No job listings found for this query.</p>`;
        return;
    }

    grid.innerHTML = state.searchResults.map((job, index) => `
        <div class="job-card">
            <div>
                <div class="job-card-header">
                    <div>
                        <h3 class="job-title">${escapeHtml(job.title)}</h3>
                        <span class="company-name">${escapeHtml(job.company)}</span>
                    </div>
                </div>

                <div class="job-tags">
                    <span class="tag-pill"><i class="fa-solid fa-location-dot"></i> ${escapeHtml(job.location || 'Remote')}</span>
                    ${job.salaryMin ? `<span class="tag-pill salary-pill">₹${(job.salaryMin/100000).toFixed(1)}L - ₹${(job.salaryMax/100000).toFixed(1)}L</span>` : ''}
                    <span class="tag-pill"><i class="fa-solid fa-calendar-days"></i> ${job.postedDate || 'Recent'}</span>
                </div>

                <p class="job-desc">${escapeHtml(job.description || 'No detailed description available.')}</p>
            </div>

            <div class="job-card-footer">
                <button class="btn btn-primary" style="flex: 1; font-size: 0.85rem;" onclick="saveExternalJob(${index})">
                    <i class="fa-solid fa-bookmark"></i> Save Job
                </button>
                ${job.redirectUrl ? `
                    <a href="${job.redirectUrl}" target="_blank" class="btn btn-secondary" style="font-size: 0.85rem;">
                        <i class="fa-solid fa-arrow-up-right-from-square"></i> Apply
                    </a>
                ` : ''}
            </div>
        </div>
    `).join('');
}

function renderApplications() {
    logDebug('renderApplications', 'ENTER');
    const grid = document.getElementById('applications-grid');
    if (!grid) return;

    if (!state.user || state.applications.length === 0) {
        grid.innerHTML = `<div style="grid-column: 1/-1; text-align: center; color: var(--text-muted); padding: 3rem; background: var(--bg-card); border-radius: var(--radius-md); border: 1px solid var(--border-color);">
            <i class="fa-solid fa-folder-open fa-3x" style="margin-bottom: 1rem; color: var(--text-dim);"></i>
            <p>No applications found. Please login to view your application tracking board.</p>
        </div>`;
        return;
    }

    let filtered = state.applications;
    if (state.currentFilter !== 'ALL') {
        filtered = state.applications.filter(a => a.status === state.currentFilter);
    }

    if (filtered.length === 0) {
        grid.innerHTML = `<div style="grid-column: 1/-1; text-align: center; color: var(--text-muted); padding: 3rem; background: var(--bg-card); border-radius: var(--radius-md); border: 1px solid var(--border-color);">
            <i class="fa-solid fa-folder-open fa-3x" style="margin-bottom: 1rem; color: var(--text-dim);"></i>
            <p>No applications found matching filter "${state.currentFilter}".</p>
        </div>`;
        return;
    }

    grid.innerHTML = filtered.map(app => `
        <div class="job-card">
            <div>
                <div class="job-card-header">
                    <div>
                        <h3 class="job-title">${escapeHtml(app.title)}</h3>
                        <span class="company-name">${escapeHtml(app.company)}</span>
                    </div>
                    <span class="status-badge badge-${app.status.toLowerCase()}">${app.status}</span>
                </div>

                <div class="job-tags">
                    <span class="tag-pill"><i class="fa-solid fa-location-dot"></i> ${escapeHtml(app.location || 'N/A')}</span>
                    ${app.salary ? `<span class="tag-pill salary-pill">₹${app.salary.toLocaleString('en-IN')}</span>` : ''}
                    ${app.appliedDate ? `<span class="tag-pill"><i class="fa-solid fa-calendar-check"></i> Applied: ${app.appliedDate}</span>` : ''}
                    ${app.assessmentDate ? `<span class="tag-pill"><i class="fa-solid fa-pen-ruler"></i> Exam: ${app.assessmentDate}</span>` : ''}
                    ${app.interviewDate ? `<span class="tag-pill"><i class="fa-solid fa-user-tie"></i> Interview: ${app.interviewDate}</span>` : ''}
                </div>

                ${app.notes ? `<p class="job-desc" style="-webkit-line-clamp: 2;"><strong>Notes:</strong> ${escapeHtml(app.notes)}</p>` : ''}
            </div>

            <div class="job-card-footer" style="flex-direction: column; align-items: stretch; gap: 0.6rem;">
                <div style="display: flex; gap: 0.5rem; align-items: center;">
                    <span style="font-size: 0.8rem; color: var(--text-muted);">Status:</span>
                    <select class="form-group" style="padding: 0.3rem 0.5rem; font-size: 0.8rem; flex: 1;" onchange="updateApplicationStatus(${app.id}, this.value)">
                        <option value="WISHLIST" ${app.status === 'WISHLIST' ? 'selected' : ''}>Wishlist</option>
                        <option value="APPLIED" ${app.status === 'APPLIED' ? 'selected' : ''}>Applied</option>
                        <option value="ASSESSMENT" ${app.status === 'ASSESSMENT' ? 'selected' : ''}>Assessment / Exam</option>
                        <option value="INTERVIEWING" ${app.status === 'INTERVIEWING' ? 'selected' : ''}>Interviewing</option>
                        <option value="OFFER" ${app.status === 'OFFER' ? 'selected' : ''}>Offer Received</option>
                        <option value="REJECTED" ${app.status === 'REJECTED' ? 'selected' : ''}>Rejected</option>
                    </select>
                </div>

                <div style="display: flex; gap: 0.5rem;">
                    <button class="btn btn-primary" style="flex: 1; font-size: 0.8rem; background: linear-gradient(135deg, #6366f1, #8b5cf6);" onclick="openAIPlanModal(${app.id})">
                        <i class="fa-solid fa-wand-magic-sparkles"></i> AI Plan
                    </button>
                    <button class="btn btn-secondary" style="font-size: 0.8rem;" onclick="openEditModal(${app.id})">
                        <i class="fa-solid fa-pen"></i> Edit
                    </button>
                    <button class="btn btn-secondary" style="color: var(--danger); border-color: rgba(239, 68, 68, 0.3); font-size: 0.8rem;" onclick="deleteApplication(${app.id})">
                        <i class="fa-solid fa-trash"></i>
                    </button>
                </div>
            </div>
        </div>
    `).join('');
}

function saveExternalJob(index) {
    const job = state.searchResults[index];
    if (!job) return;

    const payload = {
        title: job.title,
        company: job.company,
        location: job.location,
        status: 'WISHLIST',
        salary: job.salaryMin || null,
        notes: `Saved from Live Job Search. Job URL: ${job.redirectUrl || 'N/A'}`
    };

    saveJobApplication(payload);
}

// --- MODAL & FORM LOGIC ---
function openAddModal() {
    document.getElementById('modal-title').innerHTML = `<i class="fa-solid fa-briefcase"></i> Add Job Application`;
    document.getElementById('form-app-id').value = '';
    document.getElementById('app-form').reset();
    document.getElementById('form-applied-date').valueAsDate = new Date();
    document.getElementById('form-assessment-date').value = '';
    document.getElementById('app-modal').classList.add('active');
}

function openEditModal(id) {
    const app = state.applications.find(a => a.id === id);
    if (!app) return;

    document.getElementById('modal-title').innerHTML = `<i class="fa-solid fa-pen"></i> Edit Job Application`;
    document.getElementById('form-app-id').value = app.id;
    document.getElementById('form-title').value = app.title || '';
    document.getElementById('form-company').value = app.company || '';
    document.getElementById('form-location').value = app.location || '';
    document.getElementById('form-status').value = app.status || 'APPLIED';
    document.getElementById('form-applied-date').value = app.appliedDate || '';
    document.getElementById('form-assessment-date').value = app.assessmentDate || '';
    document.getElementById('form-interview-date').value = app.interviewDate || '';
    document.getElementById('form-salary').value = app.salary || '';
    document.getElementById('form-notes').value = app.notes || '';

    document.getElementById('app-modal').classList.add('active');
}

function closeModal() {
    document.getElementById('app-modal')?.classList.remove('active');
}

async function handleFormSubmit(e) {
    e.preventDefault();
    
    const id = document.getElementById('form-app-id').value;
    const payload = {
        title: document.getElementById('form-title').value,
        company: document.getElementById('form-company').value,
        location: document.getElementById('form-location').value,
        status: document.getElementById('form-status').value,
        appliedDate: document.getElementById('form-applied-date').value || null,
        assessmentDate: document.getElementById('form-assessment-date').value || null,
        interviewDate: document.getElementById('form-interview-date').value || null,
        salary: document.getElementById('form-salary').value ? parseFloat(document.getElementById('form-salary').value) : null,
        notes: document.getElementById('form-notes').value
    };

    if (id) {
        try {
            const response = await fetch(`${API_BASE}/applications/${id}`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            if (!response.ok) throw new Error('Failed to update application');
            showToast('Application updated successfully!', 'success');
            loadApplications();
            closeModal();
        } catch (err) {
            showToast('Failed to update application', 'error');
        }
    } else {
        saveJobApplication(payload);
    }
}

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    if (!container) return;

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    
    let icon = 'fa-circle-info';
    if (type === 'success') icon = 'fa-circle-check';
    if (type === 'error') icon = 'fa-circle-exclamation';

    toast.innerHTML = `<i class="fa-solid ${icon}"></i> <span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(100%)';
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}
