// State Management & Constants
const STATE = {
  accessToken: localStorage.getItem('accessToken') || null,
  refreshToken: localStorage.getItem('refreshToken') || null,
  user: null, // { id, name, email, role }
  customerProfileId: null,
  mechanicProfileId: null
};

const API_BASE = window.location.origin;

// Notification Helpers (Toasts)
function showToast(message, type = 'success') {
  const container = document.getElementById('toast-container');
  const toast = document.createElement('div');
  toast.className = `toast ${type}`;
  toast.innerHTML = `
    <div style="font-size: 1.25rem;">${type === 'success' ? '✓' : '✗'}</div>
    <div>${message}</div>
  `;
  container.appendChild(toast);
  
  setTimeout(() => {
    toast.style.opacity = '0';
    toast.style.transition = 'opacity 0.5s ease';
    setTimeout(() => toast.remove(), 500);
  }, 4000);
}

// Day/Night Theme Toggler Logic
function initTheme() {
  const currentTheme = localStorage.getItem('theme') || 'dark';
  if (currentTheme === 'light') {
    document.body.classList.remove('dark-mode');
  } else {
    document.body.classList.add('dark-mode');
  }
  updateThemeButtons();
}

function toggleTheme() {
  if (document.body.classList.contains('dark-mode')) {
    document.body.classList.remove('dark-mode');
    localStorage.setItem('theme', 'light');
  } else {
    document.body.classList.add('dark-mode');
    localStorage.setItem('theme', 'dark');
  }
  updateThemeButtons();
}

function updateThemeButtons() {
  const isDark = document.body.classList.contains('dark-mode');
  
  const sunIcon = `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="5"></circle><line x1="12" y1="1" x2="12" y2="3"></line><line x1="12" y1="21" x2="12" y2="23"></line><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"></line><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"></line><line x1="1" y1="12" x2="3" y2="12"></line><line x1="21" y1="12" x2="23" y2="12"></line><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"></line><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"></svg>`;
  const moonIcon = `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"></path></svg>`;

  document.querySelectorAll('.theme-toggle-btn, .auth-theme-btn').forEach(btn => {
    btn.innerHTML = isDark ? sunIcon : moonIcon;
  });
}

// Bind toggleTheme to window so HTML onClick handler works
window.toggleTheme = toggleTheme;

// Validation Visual Helpers
function clearErrors(formId) {
  const form = document.getElementById(formId);
  if (!form) return;
  form.querySelectorAll('.form-control').forEach(input => {
    input.classList.remove('is-invalid');
  });
  form.querySelectorAll('.invalid-feedback').forEach(div => {
    div.innerText = '';
  });
}

function showFieldError(inputId, message) {
  const input = document.getElementById(inputId);
  if (input) {
    input.classList.add('is-invalid');
  }
  const feedback = document.getElementById(`err-${inputId}`);
  if (feedback) {
    feedback.innerText = message;
  }
}

// Fetch Client wrapper (handles JWT Headers & Token Refresh)
async function apiRequest(path, options = {}) {
  options.headers = options.headers || {};
  
  if (STATE.accessToken) {
    options.headers['Authorization'] = `Bearer ${STATE.accessToken}`;
  }
  
  if (options.body && !(options.body instanceof FormData)) {
    options.headers['Content-Type'] = 'application/json';
  }

  let response = await fetch(`${API_BASE}${path}`, options);

  // Auto-refresh token on 401 Unauthorized
  if (response.status === 401 && STATE.refreshToken) {
    console.log("Access token expired. Trying refresh...");
    const refreshed = await tryTokenRefresh();
    if (refreshed) {
      options.headers['Authorization'] = `Bearer ${STATE.accessToken}`;
      response = await fetch(`${API_BASE}${path}`, options);
    } else {
      logout();
      throw new Error("Session expired. Please log in again.");
    }
  }

  if (!response.ok) {
    const errorData = await response.json().catch(() => ({ message: "An unexpected error occurred." }));
    
    if (response.status === 400 && errorData.errors) {
      const valError = new Error(errorData.message || "Validation failed");
      valError.validationErrors = errorData.errors;
      throw valError;
    }
    
    throw new Error(errorData.message || "Request failed");
  }

  if (response.status === 204) return null;
  return response.json();
}

async function tryTokenRefresh() {
  try {
    const response = await fetch(`${API_BASE}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: STATE.refreshToken })
    });
    if (response.ok) {
      const data = await response.json();
      STATE.accessToken = data.accessToken;
      STATE.refreshToken = data.refreshToken;
      localStorage.setItem('accessToken', data.accessToken);
      localStorage.setItem('refreshToken', data.refreshToken);
      return true;
    }
  } catch (e) {
    console.error("Token refresh failed", e);
  }
  return false;
}

// Session logic
function saveSession(authResponse) {
  STATE.accessToken = authResponse.accessToken;
  STATE.refreshToken = authResponse.refreshToken;
  localStorage.setItem('accessToken', authResponse.accessToken);
  localStorage.setItem('refreshToken', authResponse.refreshToken);
  
  STATE.user = {
    id: authResponse.id,
    email: authResponse.email,
    name: authResponse.name,
    role: authResponse.role
  };
  localStorage.setItem('user', JSON.stringify(STATE.user));
}

function logout() {
  STATE.accessToken = null;
  STATE.refreshToken = null;
  STATE.user = null;
  STATE.customerProfileId = null;
  STATE.mechanicProfileId = null;
  localStorage.clear();
  showView('auth-view');
  showToast("Logged out successfully");
}

// Router - Toggle display sections
function showView(viewId) {
  document.querySelectorAll('.app-view').forEach(view => {
    view.style.display = 'none';
  });
  
  const targetView = document.getElementById(viewId);
  if (targetView) {
    if (targetView.classList.contains('auth-wrapper')) {
      targetView.style.display = 'flex';
    } else {
      targetView.style.display = 'block';
    }
    targetView.classList.add('fade-in');
  }

  // Update header metadata if logged in
  const header = document.querySelector('header');
  if (viewId === 'auth-view') {
    header.style.display = 'none';
  } else {
    header.style.display = 'flex';
    document.getElementById('header-user-name').innerText = STATE.user ? STATE.user.name : '';
    const roleTag = document.getElementById('header-user-role');
    roleTag.innerText = STATE.user ? STATE.user.role : '';
    roleTag.className = `role-tag ${STATE.user ? STATE.user.role.toLowerCase() : ''}`;
  }
}

// Modal management
function openModal(modalId) {
  clearErrors('register-vehicle-form');
  document.getElementById(modalId).classList.add('active');
}

function closeModal(modalId) {
  document.getElementById(modalId).classList.remove('active');
}

// View Initializers based on Role
async function initDashboard() {
  const savedUser = localStorage.getItem('user');
  if (!STATE.accessToken || !savedUser) {
    showView('auth-view');
    toggleAuthView('login');
    return;
  }

  STATE.user = JSON.parse(savedUser);

  try {
    if (STATE.user.role === 'CUSTOMER') {
      const vehiclesPage = await apiRequest('/vehicles?page=0&size=1');
      if (vehiclesPage.content && vehiclesPage.content.length > 0) {
        STATE.customerProfileId = vehiclesPage.content[0].customerId;
      }
      showView('customer-view');
      loadCustomerDashboard();
    } else if (STATE.user.role === 'MECHANIC') {
      const bookingsPage = await apiRequest('/services?page=0&size=1');
      if (bookingsPage.content && bookingsPage.content.length > 0) {
        STATE.mechanicProfileId = bookingsPage.content[0].mechanicId;
      }
      showView('mechanic-view');
      loadMechanicDashboard();
    } else if (STATE.user.role === 'ADMIN') {
      showView('admin-view');
      loadAdminDashboard();
    }
  } catch (err) {
    console.error("Dashboard loading error", err);
    logout();
  }
}

// --- Customer Dashboard Logic ---
async function loadCustomerDashboard() {
  try {
    const vehiclesPage = await apiRequest('/vehicles?page=0&size=50');
    renderCustomerVehicles(vehiclesPage.content);

    const bookingsPage = await apiRequest('/services?page=0&size=50&sort=bookingDate,desc');
    renderCustomerBookings(bookingsPage.content);

    const serviceTypes = await apiRequest('/service-types');
    const selectType = document.getElementById('book-service-type');
    selectType.innerHTML = '<option value="">-- Choose Package --</option>';
    serviceTypes.forEach(type => {
      selectType.innerHTML += `<option value="${type.id}">${type.name} ($${type.price})</option>`;
    });

    const selectVehicle = document.getElementById('book-vehicle');
    selectVehicle.innerHTML = '<option value="">-- Choose Vehicle --</option>';
    vehiclesPage.content.forEach(veh => {
      selectVehicle.innerHTML += `<option value="${veh.id}">${veh.brand} ${veh.model} (${veh.registrationNo})</option>`;
    });

  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderCustomerVehicles(vehicles) {
  const container = document.getElementById('customer-vehicles-list');
  if (!vehicles || vehicles.length === 0) {
    container.innerHTML = '<div style="color: var(--text-muted); font-size: 0.85rem; grid-column: 1 / -1;">No registered vehicles found. Add your first vehicle above to get started!</div>';
    return;
  }
  
  container.innerHTML = '';
  vehicles.forEach(veh => {
    container.innerHTML += `
      <div class="vehicle-card">
        <div class="vehicle-name">${veh.brand} ${veh.model}</div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Plate Number:</span>
          <span class="vehicle-detail-val">${veh.registrationNo}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Manufacture Year:</span>
          <span class="vehicle-detail-val">${veh.year}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">VIN:</span>
          <span class="vehicle-detail-val" style="font-family: monospace; font-size:0.75rem;">${veh.vin}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Fuel Source:</span>
          <span class="vehicle-detail-val">${veh.fuelType}</span>
        </div>
      </div>
    `;
  });
}

function renderCustomerBookings(bookings) {
  const tbody = document.getElementById('customer-bookings-body');
  if (!bookings || bookings.length === 0) {
    tbody.innerHTML = '<tr><td colspan="6" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No active scheduled slots found.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  bookings.forEach(b => {
    let actions = '';
    if (b.status === 'PENDING' || b.status === 'CONFIRMED') {
      actions = `<button class="btn btn-danger" style="padding: 0.35rem 0.75rem; font-size: 0.8rem;" onclick="handleCancelBooking(${b.id})">Cancel</button>`;
    }

    const date = new Date(b.bookingDate);
    const dateStr = date.toLocaleDateString() + ' ' + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const mechanicStr = b.mechanicName ? b.mechanicName : '<span style="color: var(--text-muted); font-style: italic;">Awaiting Assignment</span>';

    tbody.innerHTML += `
      <tr>
        <td><strong>${b.vehicleName}</strong><br><small style="color: var(--text-muted);">${b.registrationNo}</small></td>
        <td>${b.serviceTypeName}</td>
        <td>${dateStr}</td>
        <td>${mechanicStr}</td>
        <td><span class="badge badge-${b.status.toLowerCase()}">${b.status}</span></td>
        <td>${actions}</td>
      </tr>
    `;
  });

  loadCustomerHistory();
}

async function loadCustomerHistory() {
  try {
    const historyPage = await apiRequest('/history?page=0&size=50');
    const tbody = document.getElementById('customer-history-body');
    if (!historyPage.content || historyPage.content.length === 0) {
      tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No previous records available.</td></tr>';
      return;
    }
    
    tbody.innerHTML = '';
    historyPage.content.forEach(h => {
      tbody.innerHTML += `
        <tr>
          <td>${h.completedDate}</td>
          <td><strong>${h.vehicleName}</strong><br><small style="color: var(--text-muted);">${h.registrationNo}</small></td>
          <td>${h.serviceTypeName}</td>
          <td style="color: var(--text-secondary); max-width: 300px; overflow-wrap: break-word;">${h.remarks}</td>
          <td style="font-weight: 700; color: var(--secondary);">$${h.cost.toFixed(2)}</td>
        </tr>
      `;
    });
  } catch (e) {
    console.error(e);
  }
}

// --- Mechanic Dashboard Logic ---
async function loadMechanicDashboard() {
  try {
    const bookingsPage = await apiRequest('/services?page=0&size=50');
    renderMechanicJobs(bookingsPage.content);

    const historyPage = await apiRequest('/history?page=0&size=50');
    renderMechanicHistory(historyPage.content);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderMechanicJobs(jobs) {
  const container = document.getElementById('mechanic-jobs-list');
  const activeJobs = jobs.filter(j => j.status !== 'COMPLETED' && j.status !== 'CANCELLED');

  if (!activeJobs || activeJobs.length === 0) {
    container.innerHTML = '<div style="color: var(--text-muted); padding: 1.5rem 0; grid-column: 1 / -1;">No active service bookings assigned to you.</div>';
    return;
  }

  container.innerHTML = '';
  activeJobs.forEach(job => {
    let actionBtn = '';
    if (job.status === 'CONFIRMED') {
      actionBtn = `<button class="btn btn-secondary" style="width: 100%; margin-top: 0.5rem;" onclick="handleStartService(${job.id})">Start Work</button>`;
    } else if (job.status === 'IN_PROGRESS') {
      actionBtn = `<button class="btn btn-primary" style="width: 100%; margin-top: 0.5rem;" onclick="triggerCompleteModal(${job.id})">Submit Completion & Bill</button>`;
    }

    const date = new Date(job.bookingDate);
    const dateStr = date.toLocaleDateString() + ' ' + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    container.innerHTML += `
      <div class="vehicle-card">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.5rem;">
          <div class="vehicle-name">${job.vehicleName}</div>
          <span class="badge badge-${job.status.toLowerCase()}">${job.status}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Owner Name:</span>
          <span class="vehicle-detail-val">${job.customerName}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Plate Number:</span>
          <span class="vehicle-detail-val">${job.registrationNo}</span>
        </div>
        <div class="vehicle-detail-row">
          <span class="vehicle-detail-lbl">Target Job:</span>
          <span class="vehicle-detail-val" style="color: var(--primary);">${job.serviceTypeName}</span>
        </div>
        <div class="vehicle-detail-row" style="margin-bottom: 0.5rem;">
          <span class="vehicle-detail-lbl">Schedule Date:</span>
          <span class="vehicle-detail-val">${dateStr}</span>
        </div>
        ${actionBtn}
      </div>
    `;
  });
}

function renderMechanicHistory(history) {
  const tbody = document.getElementById('mechanic-history-body');
  if (!history || history.length === 0) {
    tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No completed records.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  history.forEach(h => {
    tbody.innerHTML += `
      <tr>
        <td>${h.completedDate}</td>
        <td><strong>${h.vehicleName}</strong><br><small style="color: var(--text-muted);">${h.registrationNo}</small></td>
        <td>${h.customerName}</td>
        <td style="color: var(--text-secondary); max-width: 300px; overflow-wrap: break-word;">${h.remarks}</td>
        <td style="font-weight: 700; color: var(--secondary);">$${h.cost.toFixed(2)}</td>
      </tr>
    `;
  });
}

// --- Admin Dashboard Logic ---
async function loadAdminDashboard() {
  try {
    const stats = await apiRequest('/dashboard');
    document.getElementById('stat-total-customers').innerText = stats.totalCustomers;
    document.getElementById('stat-total-vehicles').innerText = stats.totalVehicles;
    document.getElementById('stat-todays-services').innerText = stats.todaysServices;
    document.getElementById('stat-pending-services').innerText = stats.pendingServices;
    document.getElementById('stat-completed-services').innerText = stats.completedServices;

    const bookingsPage = await apiRequest('/services?page=0&size=100&sort=bookingDate,desc');
    const mechanicsPage = await apiRequest('/mechanics?page=0&size=100');
    
    renderAdminBookings(bookingsPage.content, mechanicsPage.content);
    renderAdminMechanics(mechanicsPage.content);

    const customersPage = await apiRequest('/customers?page=0&size=100');
    renderAdminCustomers(customersPage.content);

    const serviceTypes = await apiRequest('/service-types');
    renderAdminServiceTypes(serviceTypes);

    const serviceCenters = await apiRequest('/service-centers');
    renderAdminServiceCenters(serviceCenters);

  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderAdminBookings(bookings, mechanics) {
  const tbody = document.getElementById('admin-bookings-body');
  if (!bookings || bookings.length === 0) {
    tbody.innerHTML = '<tr><td colspan="7" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No scheduled service bookings.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  bookings.forEach(b => {
    let assignSelect = '<span style="color: var(--text-muted); font-style: italic;">Complete</span>';
    
    if (b.status === 'PENDING' || b.status === 'CONFIRMED' || b.status === 'IN_PROGRESS') {
      assignSelect = `<select class="form-control" style="padding: 0.35rem 0.5rem; font-size: 0.85rem;" onchange="handleAssignMechanic(${b.id}, this.value)">`;
      assignSelect += `<option value="">Assign Staff</option>`;
      mechanics.forEach(m => {
        const selected = b.mechanicId === m.id ? 'selected' : '';
        assignSelect += `<option value="${m.id}" ${selected}>${m.name} (${m.specialization})</option>`;
      });
      assignSelect += `</select>`;
    }

    const date = new Date(b.bookingDate);
    const dateStr = date.toLocaleDateString() + ' ' + date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    tbody.innerHTML += `
      <tr>
        <td><strong>${b.vehicleName}</strong><br><small style="color: var(--text-muted);">${b.registrationNo}</small></td>
        <td>${b.customerName}</td>
        <td>${b.serviceTypeName}</td>
        <td>${dateStr}</td>
        <td><span class="badge badge-${b.status.toLowerCase()}">${b.status}</span></td>
        <td>${assignSelect}</td>
        <td>
          ${b.status !== 'CANCELLED' && b.status !== 'COMPLETED' ? 
            `<button class="btn btn-danger" style="padding: 0.35rem 0.75rem; font-size: 0.8rem;" onclick="handleCancelBooking(${b.id})">Cancel</button>` : ''}
        </td>
      </tr>
    `;
  });
}

function renderAdminMechanics(mechanics) {
  const tbody = document.getElementById('admin-mechanics-body');
  if (!mechanics || mechanics.length === 0) {
    tbody.innerHTML = '<tr><td colspan="4" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No mechanics registered.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  mechanics.forEach(m => {
    tbody.innerHTML += `
      <tr>
        <td><strong>${m.name}</strong></td>
        <td>${m.email}</td>
        <td>${m.specialization}</td>
        <td>${m.experience} Years</td>
      </tr>
    `;
  });
}

function renderAdminCustomers(customers) {
  const tbody = document.getElementById('admin-customers-body');
  if (!customers || customers.length === 0) {
    tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No customers registered.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  customers.forEach(c => {
    tbody.innerHTML += `
      <tr>
        <td><strong>${c.name}</strong></td>
        <td>${c.email}</td>
        <td>${c.phone}</td>
        <td>${c.address}</td>
        <td>
          <button class="btn btn-danger" style="padding: 0.35rem 0.75rem; font-size: 0.8rem;" onclick="handleDeleteCustomer(${c.id})">Delete</button>
        </td>
      </tr>
    `;
  });
}

function renderAdminServiceTypes(types) {
  const tbody = document.getElementById('admin-types-body');
  if (!types || types.length === 0) {
    tbody.innerHTML = '<tr><td colspan="3" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No packages added.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  types.forEach(t => {
    tbody.innerHTML += `
      <tr>
        <td><strong>${t.name}</strong></td>
        <td>${t.description}</td>
        <td style="font-weight: 700; color: var(--primary);">$${t.price.toFixed(2)}</td>
      </tr>
    `;
  });
}

function renderAdminServiceCenters(centers) {
  const tbody = document.getElementById('admin-centers-body');
  if (!centers || centers.length === 0) {
    tbody.innerHTML = '<tr><td colspan="3" style="text-align: center; color: var(--text-muted); padding: 1.5rem 0;">No centers added.</td></tr>';
    return;
  }

  tbody.innerHTML = '';
  centers.forEach(c => {
    tbody.innerHTML += `
      <tr>
        <td><strong>${c.name}</strong></td>
        <td>${c.address}</td>
        <td>${c.phone}</td>
      </tr>
    `;
  });
}

// --- Dynamic Validations (Client-Side) ---

function validateEmail(email) {
  const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return re.test(String(email).toLowerCase());
}

function validateVin(vin) {
  const re = /^[A-HJ-NPR-Z0-9]{17}$/;
  return re.test(String(vin).toUpperCase());
}

function validateReg(reg) {
  const re = /^[A-Z0-9 -]{4,15}$/;
  return re.test(String(reg).toUpperCase());
}

// --- API Submit Handlers ---

window.handleLogin = async function(event) {
  event.preventDefault();
  clearErrors('login-form');

  const email = document.getElementById('login-email').value.trim();
  const password = document.getElementById('login-password').value;

  let hasError = false;
  if (!email) {
    showFieldError('login-email', 'Email is required');
    hasError = true;
  } else if (!validateEmail(email)) {
    showFieldError('login-email', 'Please enter a valid email format');
    hasError = true;
  }

  if (!password) {
    showFieldError('login-password', 'Password is required');
    hasError = true;
  }

  if (hasError) return;

  try {
    const data = await apiRequest('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });
    saveSession(data);
    showToast(`Welcome back, ${data.name}!`);
    initDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleRegister = async function(event) {
  event.preventDefault();
  clearErrors('signup-form');

  const name = document.getElementById('register-name').value.trim();
  const email = document.getElementById('register-email').value.trim();
  const password = document.getElementById('register-password').value;
  const phone = document.getElementById('register-phone').value.trim();
  const address = document.getElementById('register-address').value.trim();

  let hasError = false;
  if (!name) {
    showFieldError('register-name', 'Name is required');
    hasError = true;
  } else if (name.length < 2 || name.length > 50) {
    showFieldError('register-name', 'Name must be between 2 and 50 characters');
    hasError = true;
  }

  if (!email) {
    showFieldError('register-email', 'Email is required');
    hasError = true;
  } else if (!validateEmail(email)) {
    showFieldError('register-email', 'Please enter a valid email address');
    hasError = true;
  }

  if (!password) {
    showFieldError('register-password', 'Password is required');
    hasError = true;
  } else if (password.length < 6 || password.length > 40) {
    showFieldError('register-password', 'Password must be between 6 and 40 characters');
    hasError = true;
  }

  if (!phone) {
    showFieldError('register-phone', 'Phone number is required');
    hasError = true;
  } else if (phone.length < 10 || phone.length > 15) {
    showFieldError('register-phone', 'Phone must be between 10 and 15 digits');
    hasError = true;
  }

  if (!address) {
    showFieldError('register-address', 'Address is required');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ name, email, password, phone, address })
    });
    showToast("Registration successful! Logging in...");
    const loginData = await apiRequest('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });
    saveSession(loginData);
    initDashboard();
  } catch (err) {
    if (err.validationErrors) {
      Object.keys(err.validationErrors).forEach(key => {
        showFieldError(`register-${key}`, err.validationErrors[key]);
      });
    } else {
      showToast(err.message, 'error');
    }
  }
};

window.handleRegisterVehicle = async function(event) {
  event.preventDefault();
  clearErrors('register-vehicle-form');

  const brand = document.getElementById('veh-brand').value.trim();
  const model = document.getElementById('veh-model').value.trim();
  const yearStr = document.getElementById('veh-year').value;
  const registrationNo = document.getElementById('veh-reg').value.trim().toUpperCase();
  const fuelType = document.getElementById('veh-fuel').value;
  const vin = document.getElementById('veh-vin').value.trim().toUpperCase();

  let hasError = false;
  if (!brand) {
    showFieldError('veh-brand', 'Brand is required');
    hasError = true;
  }
  if (!model) {
    showFieldError('veh-model', 'Model is required');
    hasError = true;
  }
  
  const year = parseInt(yearStr);
  if (isNaN(year) || year < 1900 || year > 2030) {
    showFieldError('veh-year', 'Year must be between 1900 and 2030');
    hasError = true;
  }

  if (!registrationNo) {
    showFieldError('veh-reg', 'Registration plate is required');
    hasError = true;
  } else if (!validateReg(registrationNo)) {
    showFieldError('veh-reg', 'Invalid registration (4-15 chars, alphanumeric/spaces)');
    hasError = true;
  }

  if (!vin) {
    showFieldError('veh-vin', 'VIN number is required');
    hasError = true;
  } else if (!validateVin(vin)) {
    showFieldError('veh-vin', 'VIN must be exactly 17 alphanumeric characters (excluding I, O, Q)');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest('/vehicles', {
      method: 'POST',
      body: JSON.stringify({ brand, model, year, registrationNo, fuelType, vin })
    });
    showToast("Vehicle registered successfully!");
    closeModal('vehicle-modal');
    loadCustomerDashboard();
  } catch (err) {
    if (err.validationErrors) {
      Object.keys(err.validationErrors).forEach(key => {
        showFieldError(`veh-${key}`, err.validationErrors[key]);
      });
    } else {
      showToast(err.message, 'error');
    }
  }
};

window.handleBookService = async function(event) {
  event.preventDefault();
  clearErrors('book-service-form');

  const vehicleIdStr = document.getElementById('book-vehicle').value;
  const serviceTypeIdStr = document.getElementById('book-service-type').value;
  const bookingDateStr = document.getElementById('book-date').value;

  let hasError = false;
  if (!vehicleIdStr) {
    showFieldError('book-vehicle', 'Please select a vehicle');
    hasError = true;
  }
  if (!serviceTypeIdStr) {
    showFieldError('book-service-type', 'Please select a service type');
    hasError = true;
  }

  if (!bookingDateStr) {
    showFieldError('book-date', 'Please choose an appointment date');
    hasError = true;
  } else {
    const bookingDate = new Date(bookingDateStr);
    const now = new Date();
    if (bookingDate <= now) {
      showFieldError('book-date', 'Booking date must be in the future');
      hasError = true;
    }
  }

  if (hasError) return;

  try {
    await apiRequest('/services/book', {
      method: 'POST',
      body: JSON.stringify({ 
        vehicleId: parseInt(vehicleIdStr), 
        serviceTypeId: parseInt(serviceTypeIdStr), 
        bookingDate: bookingDateStr 
      })
    });
    showToast("Service booked successfully!");
    document.getElementById('book-service-form').reset();
    loadCustomerDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleCancelBooking = async function(id) {
  if (!confirm("Are you sure you want to cancel this service booking?")) return;
  try {
    await apiRequest(`/services/${id}`, {
      method: 'DELETE'
    });
    showToast("Service booking cancelled");
    if (STATE.user.role === 'CUSTOMER') {
      loadCustomerDashboard();
    } else {
      loadAdminDashboard();
    }
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleStartService = async function(id) {
  try {
    await apiRequest(`/services/${id}`, {
      method: 'PUT',
      body: JSON.stringify({ status: 'IN_PROGRESS' })
    });
    showToast("Service work started");
    loadMechanicDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

let activeBookingToComplete = null;
window.triggerCompleteModal = function(id) {
  activeBookingToComplete = id;
  clearErrors('complete-service-form');
  document.getElementById('complete-cost').value = '';
  document.getElementById('complete-remarks').value = '';
  openModal('complete-modal');
};

window.handleCompleteServiceSubmit = async function(event) {
  event.preventDefault();
  clearErrors('complete-service-form');

  const remarks = document.getElementById('complete-remarks').value.trim();
  const costStr = document.getElementById('complete-cost').value;

  let hasError = false;
  if (!remarks) {
    showFieldError('complete-remarks', 'Service remarks are required');
    hasError = true;
  }

  const cost = parseFloat(costStr);
  if (isNaN(cost) || cost <= 0) {
    showFieldError('complete-cost', 'Please enter a valid positive cost amount');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest(`/services/${activeBookingToComplete}/complete`, {
      method: 'POST',
      body: JSON.stringify({ remarks, cost })
    });
    showToast("Service completed & invoice created!");
    closeModal('complete-modal');
    loadMechanicDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleAssignMechanic = async function(bookingId, mechanicId) {
  if (!mechanicId) return;
  try {
    await apiRequest(`/services/${bookingId}`, {
      method: 'PUT',
      body: JSON.stringify({ mechanicId: parseInt(mechanicId) })
    });
    showToast("Staff assigned and slot confirmed!");
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleCreateMechanic = async function(event) {
  event.preventDefault();
  clearErrors('create-mechanic-form');

  const name = document.getElementById('mech-name').value.trim();
  const email = document.getElementById('mech-email').value.trim();
  const password = document.getElementById('mech-pass').value;
  const specialization = document.getElementById('mech-spec').value.trim();
  const expStr = document.getElementById('mech-exp').value;

  let hasError = false;
  if (!name) {
    showFieldError('mech-name', 'Name is required');
    hasError = true;
  }
  if (!email || !validateEmail(email)) {
    showFieldError('mech-email', 'A valid email is required');
    hasError = true;
  }
  if (!password || password.length < 6) {
    showFieldError('mech-pass', 'Password must be at least 6 characters');
    hasError = true;
  }
  if (!specialization) {
    showFieldError('mech-spec', 'Specialization is required');
    hasError = true;
  }
  const experience = parseInt(expStr);
  if (isNaN(experience) || experience < 0) {
    showFieldError('mech-exp', 'Experience must be 0 or greater');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest('/mechanics', {
      method: 'POST',
      body: JSON.stringify({ name, email, password, specialization, experience })
    });
    showToast("Mechanic registered successfully!");
    document.getElementById('create-mechanic-form').reset();
    loadAdminDashboard();
  } catch (err) {
    if (err.validationErrors) {
      Object.keys(err.validationErrors).forEach(key => {
        showFieldError(`mech-${key}`, err.validationErrors[key]);
      });
    } else {
      showToast(err.message, 'error');
    }
  }
};

window.handleCreateServiceType = async function(event) {
  event.preventDefault();
  clearErrors('create-type-form');

  const name = document.getElementById('type-name').value.trim();
  const description = document.getElementById('type-desc').value.trim();
  const priceStr = document.getElementById('type-price').value;

  let hasError = false;
  if (!name) {
    showFieldError('type-name', 'Package name is required');
    hasError = true;
  }
  if (!description) {
    showFieldError('type-desc', 'Description is required');
    hasError = true;
  }
  const price = parseFloat(priceStr);
  if (isNaN(price) || price <= 0) {
    showFieldError('type-price', 'Price must be a positive number');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest('/service-types', {
      method: 'POST',
      body: JSON.stringify({ name, description, price })
    });
    showToast("Service type configured!");
    document.getElementById('create-type-form').reset();
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleCreateServiceCenter = async function(event) {
  event.preventDefault();
  clearErrors('create-center-form');

  const name = document.getElementById('center-name').value.trim();
  const address = document.getElementById('center-addr').value.trim();
  const phone = document.getElementById('center-phone').value.trim();

  let hasError = false;
  if (!name) {
    showFieldError('center-name', 'Center name is required');
    hasError = true;
  }
  if (!address) {
    showFieldError('center-addr', 'Address is required');
    hasError = true;
  }
  if (!phone) {
    showFieldError('center-phone', 'Phone is required');
    hasError = true;
  }

  if (hasError) return;

  try {
    await apiRequest('/service-centers', {
      method: 'POST',
      body: JSON.stringify({ name, address, phone })
    });
    showToast("Service center branch added!");
    document.getElementById('create-center-form').reset();
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

window.handleDeleteCustomer = async function(id) {
  if (!confirm("Are you sure you want to permanently delete this customer? This cascades to all vehicles and history!")) return;
  try {
    await apiRequest(`/customers/${id}`, {
      method: 'DELETE'
    });
    showToast("Customer deleted");
    loadAdminDashboard();
  } catch (err) {
    showToast(err.message, 'error');
  }
};

// UI Toggles
window.toggleAuthView = function(mode) {
  clearErrors('login-form');
  clearErrors('signup-form');

  const loginDiv = document.getElementById('login-container');
  const signupDiv = document.getElementById('signup-container');

  if (mode === 'signup') {
    loginDiv.style.display = 'none';
    signupDiv.style.display = 'block';
  } else {
    loginDiv.style.display = 'block';
    signupDiv.style.display = 'none';
  }
};

window.switchAdminTab = function(tabName) {
  document.querySelectorAll('.admin-tab-content').forEach(el => el.style.display = 'none');
  document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
  
  document.getElementById(`admin-tab-${tabName}`).style.display = 'block';
  event.target.classList.add('active');
};

window.logoutUser = function() {
  logout();
};

// Initialize Application
document.addEventListener('DOMContentLoaded', () => {
  initTheme();
  initDashboard();
});
