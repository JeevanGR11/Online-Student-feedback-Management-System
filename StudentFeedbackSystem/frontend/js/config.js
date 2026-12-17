/**
 * Shared API & Session Configuration for Online Student Feedback Management System
 */
(function (window) {
  const isLocalFile = window.location.protocol === "file:";
  const currentPort = window.location.port;
  const devStaticPorts = ["5500", "5501", "8000", "3000"];

  // When served by Nginx (Docker port 80/443/custom) or Spring Boot (8080), use same-origin /api.
  // When opened via Live Server / Python static server / file://, target http://localhost:8080/api.
  const apiBaseUrl =
    !isLocalFile && !devStaticPorts.includes(currentPort)
      ? "/api"
      : "http://localhost:8080/api";

  const SESSION_KEY = "sfms_auth_session";

  function getSession() {
    try {
      const raw = sessionStorage.getItem(SESSION_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setSession(sessionData) {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(sessionData));
  }

  function clearSession() {
    sessionStorage.removeItem(SESSION_KEY);
  }

  function getRoleHomePath(role, inPagesFolder) {
    const prefix = inPagesFolder ? "" : "pages/";
    switch ((role || "").toUpperCase()) {
      case "STUDENT":
        return prefix + "student-dashboard.html";
      case "TEACHER":
        return prefix + "teacher-dashboard.html";
      case "ADMIN":
        return prefix + "admin-dashboard.html";
      default:
        return inPagesFolder ? "../index.html" : "index.html";
    }
  }

  function getLoginPath(role, inPagesFolder) {
    const prefix = inPagesFolder ? "" : "pages/";
    switch ((role || "").toUpperCase()) {
      case "STUDENT":
        return prefix + "student-login.html";
      case "TEACHER":
        return prefix + "teacher-login.html";
      case "ADMIN":
        return prefix + "admin-login.html";
      default:
        return inPagesFolder ? "../index.html" : "index.html";
    }
  }

  async function apiFetch(endpoint, options = {}) {
    const session = getSession();
    const headers = Object.assign(
      { "Content-Type": "application/json" },
      options.headers || {}
    );

    if (session && session.token) {
      headers["Authorization"] = "Bearer " + session.token;
    }

    const response = await fetch(apiBaseUrl + endpoint, Object.assign({}, options, { headers }));
    const contentType = response.headers.get("content-type") || "";
    const payload = contentType.includes("application/json")
      ? await response.json()
      : await response.text();

    if (!response.ok) {
      const message =
        (payload && payload.message) ||
        (payload && payload.error) ||
        (typeof payload === "string" && payload) ||
        "Request failed with status " + response.status;
      const err = new Error(message);
      err.status = response.status;
      err.payload = payload;
      throw err;
    }

    return payload;
  }

  function requireRole(expectedRole) {
    const session = getSession();
    if (!session || !session.token || !session.user) {
      window.location.href = getLoginPath(expectedRole, true);
      return null;
    }
    if ((session.user.role || "").toUpperCase() !== expectedRole.toUpperCase()) {
      window.location.href = getRoleHomePath(session.user.role, true);
      return null;
    }
    return session;
  }

  function logout() {
    clearSession();
    window.location.href = "../index.html";
  }

  window.SFMS = {
    apiBaseUrl,
    getSession,
    setSession,
    clearSession,
    apiFetch,
    requireRole,
    logout,
    getRoleHomePath,
    getLoginPath,
  };
})(window);
