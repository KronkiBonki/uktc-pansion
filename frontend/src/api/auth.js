// API client for the Spring Boot backend (REST, /api/v1).
// In development the SPA is served behind nginx which proxies /api -> backend:8080.
// In production set REACT_APP_API_URL to the backend origin (e.g. https://api.example.com).
const ORIGIN = (process.env.REACT_APP_API_URL || "").replace(/\/+$/, "");
const API_BASE = `${ORIGIN}/api/v1`;

export const SYSTEM_ADMIN_EMAIL = (process.env.REACT_APP_SYSTEM_ADMIN_EMAIL || "konstantinnikolaev2022@gmail.com")
  .trim()
  .toLowerCase();

// Email domains allowed to sign up on their own (empty = any); same value as the backend's.
export const SIGNUP_EMAIL_DOMAINS = (process.env.REACT_APP_SIGNUP_EMAIL_DOMAINS || "")
  .split(",")
  .map((domain) => domain.trim().toLowerCase().replace(/^@/, ""))
  .filter(Boolean);

export { API_BASE };

const parseJson = async (response) => {
  try {
    return await response.json();
  } catch {
    return {};
  }
};

const requestJson = async (url, options = {}, { throwOnError = true } = {}) => {
  const response = await fetch(url, options);
  const data = await parseJson(response);

  if (!response.ok && throwOnError) {
    const error = new Error(data?.message || "Request failed");
    error.status = response.status;
    error.data = data;
    throw error;
  }

  return data;
};

const authHeaders = (token, extra = {}) => ({
  ...extra,
  Authorization: `Bearer ${token}`,
});

const jsonHeaders = (token) => authHeaders(token, { "Content-Type": "application/json" });

const jsonBody = (token, method, body) => ({
  method,
  headers: jsonHeaders(token),
  body: JSON.stringify(body),
});

export const login = async (email, password) =>
  requestJson(
    `${API_BASE}/auth/login`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email, password }),
    },
    { throwOnError: false }
  );

export const register = async (name, email, password, dormitory = null) =>
  requestJson(
    `${API_BASE}/auth/register`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name, email, password, dormitory }),
    },
    { throwOnError: false }
  );

export const requestPasswordReset = async (email) =>
  requestJson(`${API_BASE}/auth/password-reset/request`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email }),
  });

export const resetPassword = async (token, password) =>
  requestJson(`${API_BASE}/auth/password-reset/confirm`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ token, password }),
  });

export const verifyEmail = async (token) =>
  requestJson(`${API_BASE}/auth/verify-email`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ token }),
  });

export const getUserInfo = async (token) =>
  requestJson(
    `${API_BASE}/users/me`,
    {
      headers: authHeaders(token),
    },
    { throwOnError: false }
  );

export const getCurrentUser = async (token) => {
  const data = await getUserInfo(token);
  return data?.user || null;
};

export const getMyHistory = async (token) =>
  requestJson(`${API_BASE}/enrollment/history`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const updateStatus = async (token, payload) =>
  requestJson(`${API_BASE}/enrollment/status`, jsonBody(token, "POST", payload));

export const getPendingRequests = async (token) =>
  requestJson(`${API_BASE}/enrollment/requests/pending`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getWeekRecords = async (token) =>
  requestJson(`${API_BASE}/enrollment/records/week`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getNotificationFeed = async (token) =>
  requestJson(`${API_BASE}/notifications/feed`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getOccupancySummary = async (token) =>
  requestJson(`${API_BASE}/enrollment/reports/occupancy`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getRoster = async (token) =>
  requestJson(`${API_BASE}/enrollment/roster`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const approveUnenrollment = async (token, statusId, reviewSignature) =>
  requestJson(
    `${API_BASE}/enrollment/requests/${statusId}/approve`,
    jsonBody(token, "POST", { reviewSignature })
  );

export const rejectUnenrollment = async (token, statusId, reviewSignature) =>
  requestJson(
    `${API_BASE}/enrollment/requests/${statusId}/reject`,
    jsonBody(token, "POST", { reviewSignature })
  );

export const bulkApproveUnenrollment = async (token, statusIds, reviewSignature) =>
  requestJson(
    `${API_BASE}/enrollment/requests/bulk/approve`,
    jsonBody(token, "POST", { statusIds, reviewSignature })
  );

export const bulkRejectUnenrollment = async (token, statusIds, reviewSignature) =>
  requestJson(
    `${API_BASE}/enrollment/requests/bulk/reject`,
    jsonBody(token, "POST", { statusIds, reviewSignature })
  );

export const getCalendarData = async (token, month) =>
  requestJson(`${API_BASE}/calendar?month=${encodeURIComponent(month)}`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const createCalendarEvent = async (token, payload) =>
  requestJson(`${API_BASE}/calendar/events`, jsonBody(token, "POST", payload));

export const updateCalendarEvent = async (token, payload) => {
  const { eventId, ...body } = payload;
  return requestJson(`${API_BASE}/calendar/events/${eventId}`, jsonBody(token, "PUT", body));
};

export const deleteCalendarEvent = async (token, eventId) =>
  requestJson(`${API_BASE}/calendar/events/${eventId}`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

export const getRecentNotifications = async (token) =>
  requestJson(`${API_BASE}/notifications`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getUsers = async (token) =>
  requestJson(`${API_BASE}/users`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const createManagedUser = async (token, payload) =>
  requestJson(`${API_BASE}/users`, jsonBody(token, "POST", payload));

export const updateUser = async (token, payload) => {
  const { userId, ...body } = payload;
  return requestJson(`${API_BASE}/users/${userId}`, jsonBody(token, "PUT", body));
};

export const deleteUser = async (token, userId) =>
  requestJson(`${API_BASE}/users/${userId}`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

export const deleteNotification = async (token, notificationId) =>
  requestJson(`${API_BASE}/notifications/${notificationId}`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

export const clearNotifications = async (token) =>
  requestJson(`${API_BASE}/notifications`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

// --- Repair requests -------------------------------------------------------

export const createRepairRequest = async (token, payload) =>
  requestJson(`${API_BASE}/repairs`, jsonBody(token, "POST", payload));

export const getMyRepairRequests = async (token) =>
  requestJson(`${API_BASE}/repairs/mine`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getRepairRequests = async (token) =>
  requestJson(`${API_BASE}/repairs`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const changeRepairStatus = async (token, id, status, comment) =>
  requestJson(`${API_BASE}/repairs/${id}/status`, jsonBody(token, "PUT", { status, comment }));

// --- Profile picture -------------------------------------------------------

export const setAvatar = async (token, image) =>
  requestJson(`${API_BASE}/users/me/avatar`, jsonBody(token, "PUT", { image }));

export const removeAvatar = async (token) =>
  requestJson(`${API_BASE}/users/me/avatar`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

// --- Announcements ---------------------------------------------------------

export const getAnnouncements = async (token) =>
  requestJson(`${API_BASE}/announcements`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getManagedAnnouncements = async (token) =>
  requestJson(`${API_BASE}/announcements/manage`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const createAnnouncement = async (token, payload) =>
  requestJson(`${API_BASE}/announcements`, jsonBody(token, "POST", payload));

export const updateAnnouncement = async (token, id, payload) =>
  requestJson(`${API_BASE}/announcements/${id}`, jsonBody(token, "PUT", payload));

export const deleteAnnouncement = async (token, id) =>
  requestJson(`${API_BASE}/announcements/${id}`, {
    method: "DELETE",
    headers: authHeaders(token),
  });

// --- Counselor duty --------------------------------------------------------

// dormitory: "1", "2" or "both"
export const setDuty = async (token, dormitory) =>
  requestJson(`${API_BASE}/users/me/duty`, jsonBody(token, "PUT", { dormitory }));

// --- Kitchen & laundry -----------------------------------------------------

export const getKitchen = async (token) =>
  requestJson(`${API_BASE}/kitchen`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

// payload: { devices: ["oven", "stove2", "washer1", "dryer"], note }
export const createKitchenRequest = async (token, payload) =>
  requestJson(`${API_BASE}/kitchen/requests`, jsonBody(token, "POST", payload));

// action: "approve" | "reject" | "finish" | "cancel"
export const kitchenRequestAction = async (token, id, action) =>
  requestJson(`${API_BASE}/kitchen/requests/${id}/${action}`, jsonBody(token, "POST", {}));

export const releaseKitchenDevice = async (token, id, device) =>
  requestJson(`${API_BASE}/kitchen/requests/${id}/devices/${device}/release`, jsonBody(token, "POST", {}));

// --- SOS -------------------------------------------------------------------

// category: "sick" | "injury" | "room" | "safety" | "other"
export const raiseSos = async (token, category, message) =>
  requestJson(`${API_BASE}/sos`, jsonBody(token, "POST", { category, message }));

export const getMySos = async (token) =>
  requestJson(`${API_BASE}/sos/mine`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getActiveSos = async (token) =>
  requestJson(`${API_BASE}/sos/active`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getRecentSos = async (token) =>
  requestJson(`${API_BASE}/sos/recent`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const acknowledgeSos = async (token, id) =>
  requestJson(`${API_BASE}/sos/${id}/acknowledge`, jsonBody(token, "POST", {}));

export const resolveSos = async (token, id, note) =>
  requestJson(`${API_BASE}/sos/${id}/resolve`, jsonBody(token, "POST", { note }));

// --- Room inspections ------------------------------------------------------

export const getInspectionBoard = async (token) =>
  requestJson(`${API_BASE}/inspections/today`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

// parts: [{ part: "small"|"big"|"corridor"|"toilet"|"bathroom", rating: "clean"|"ok"|"dirty", note }]
export const saveInspection = async (token, dormitory, unit, parts, recheck) =>
  requestJson(`${API_BASE}/inspections/today`, jsonBody(token, "PUT", { dormitory, unit, parts, recheck }));

export const getMyInspection = async (token) =>
  requestJson(`${API_BASE}/inspections/mine`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

// --- Discipline (оборки, noise reports) -----------------------------------

const getJson = (token, path) =>
  requestJson(`${API_BASE}${path}`, {
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const getDisciplineBoard = async (token) => getJson(token, "/discipline/board");

export const getStudentDiscipline = async (token, studentId) => getJson(token, `/discipline/students/${studentId}`);

export const getMyDiscipline = async (token) => getJson(token, "/discipline/mine");

// reason: "noise" | "curfew" | "dirty_room" | "behavior" | "other"
export const givePenalty = async (token, studentId, amount, reason, note) =>
  requestJson(`${API_BASE}/discipline/penalties`, jsonBody(token, "POST", { student_id: studentId, amount, reason, note }));

export const cancelPenalty = async (token, id, note) =>
  requestJson(`${API_BASE}/discipline/penalties/${id}/cancel`, jsonBody(token, "POST", { note }));

// status: "done" | "missed"
export const markCleanup = async (token, studentId, status) =>
  requestJson(`${API_BASE}/discipline/sessions`, jsonBody(token, "POST", { student_id: studentId, status }));

export const undoCleanup = async (token, sessionId) =>
  requestJson(`${API_BASE}/discipline/sessions/${sessionId}`, {
    method: "DELETE",
    headers: authHeaders(token, { Accept: "application/json" }),
  });

export const reportNoise = async (token, room, note) =>
  requestJson(`${API_BASE}/discipline/noise`, jsonBody(token, "POST", { room, note }));

export const getMyNoiseReports = async (token) => getJson(token, "/discipline/noise/mine");

export const getNoiseReports = async (token) => getJson(token, "/discipline/noise");

export const handleNoiseReport = async (token, id, note) =>
  requestJson(`${API_BASE}/discipline/noise/${id}/handle`, jsonBody(token, "POST", { note }));

// --- Dorm rules ------------------------------------------------------------

export const getRules = async (token) => getJson(token, "/rules");

export const updateRules = async (token, body) => requestJson(`${API_BASE}/rules`, jsonBody(token, "PUT", { body }));

export const acknowledgeRules = async (token) =>
  requestJson(`${API_BASE}/rules/acknowledge`, jsonBody(token, "POST", {}));

// --- Dorm map & evacuations ------------------------------------------------

export const getDormMap = async (token, dormitory) =>
  getJson(token, `/map${dormitory ? `?dormitory=${encodeURIComponent(dormitory)}` : ""}`);

export const getActiveEvacuations = async (token) => getJson(token, "/evacuations/active");

export const getRecentEvacuations = async (token) => getJson(token, "/evacuations/recent");

export const startEvacuation = async (token, dormitory, drill) =>
  requestJson(`${API_BASE}/evacuations`, jsonBody(token, "POST", { dormitory, drill }));

export const setEvacuationOut = async (token, evacuationId, studentId, out) =>
  requestJson(`${API_BASE}/evacuations/${evacuationId}/students/${studentId}`, jsonBody(token, "PUT", { out }));

export const markMyselfOut = async (token) =>
  requestJson(`${API_BASE}/evacuations/active/me`, jsonBody(token, "POST", {}));

export const endEvacuation = async (token, evacuationId) =>
  requestJson(`${API_BASE}/evacuations/${evacuationId}/end`, jsonBody(token, "POST", {}));

// --- Sick today & visitors -------------------------------------------------

export const reportSick = async (token, note) => requestJson(`${API_BASE}/sick`, jsonBody(token, "POST", { note }));

export const cancelSick = async (token) =>
  requestJson(`${API_BASE}/sick/today`, { method: "DELETE", headers: authHeaders(token, { Accept: "application/json" }) });

export const getMySick = async (token) => getJson(token, "/sick/mine");

export const getSickToday = async (token) => getJson(token, "/sick/today");

export const requestVisit = async (token, visit) => requestJson(`${API_BASE}/visits`, jsonBody(token, "POST", visit));

export const getMyVisits = async (token) => getJson(token, "/visits/mine");

export const getVisits = async (token) => getJson(token, "/visits");

// status: "approved" | "rejected" | "inside" | "left" | "cancelled"
export const moveVisit = async (token, id, status) =>
  requestJson(`${API_BASE}/visits/${id}/status`, jsonBody(token, "POST", { status }));

// --- Statistics ------------------------------------------------------------

// period: "day" | "week" | "month" | "term" | "year"; dormitory: "1" | "2" | "" (both)
export const getStats = async (token, period, dormitory) =>
  getJson(token, `/stats?period=${encodeURIComponent(period)}${dormitory ? `&dormitory=${encodeURIComponent(dormitory)}` : ""}`);

// --- Demo mode --------------------------------------------------------------

export const getDemoStatus = async (token) => getJson(token, "/demo");

export const getDemoBanner = async (token) => getJson(token, "/demo/banner");

export const loadDemo = async (token) => requestJson(`${API_BASE}/demo/load`, jsonBody(token, "POST", {}));

export const clearDemo = async (token) => requestJson(`${API_BASE}/demo/clear`, jsonBody(token, "POST", {}));
