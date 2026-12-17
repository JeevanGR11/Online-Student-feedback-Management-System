/**
 * Shared API & Session Configuration for Online Student Feedback Management System
 */
(function (window) {
  const configuredBase =
    window.SFMS_ENV && typeof window.SFMS_ENV.API_BASE_URL === "string"
      ? window.SFMS_ENV.API_BASE_URL.trim()
      : "";

  // Default to same-origin /api (Nginx reverse proxy, Spring Boot, or CDN rewrite)
  let resolvedBaseUrl = configuredBase ? configuredBase.replace(/\/+$/, "") : "/api";

  // DEV_ONLY_START
  const hostname = window.location.hostname || "";
  const isLocalHost =
    window.location.protocol === "file:" ||
    hostname === "localhost" ||
    hostname === "127.0.0.1";
  const devStaticPorts = ["5500", "5501", "8000", "3000"];

  if (
    !configuredBase &&
    isLocalHost &&
    (window.location.protocol === "file:" || devStaticPorts.includes(window.location.port))
  ) {
    resolvedBaseUrl = "http://localhost:8080/api";
  }
  // DEV_ONLY_END

  const apiBaseUrl = resolvedBaseUrl;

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

    let response;
    try {
      response = await fetch(apiBaseUrl + endpoint, Object.assign({}, options, { headers }));
    } catch (networkErr) {
      const err = new Error(
        "Unable to reach the backend server. Please verify the service is online and try again."
      );
      err.status = 0;
      err.cause = networkErr;
      throw err;
    }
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
