/**
 * Shared Login Page Controller
 * Handles password visibility toggle, single Quick Demo Login autofill (no auto-login),
 * client-side validation, and backend authentication via /api/auth/login.
 */
(function (window, document) {
  document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("loginForm");
    if (!form) return;

    const expectedRole = (form.dataset.role || "").toUpperCase();
    const userIdInput = document.getElementById("userId");
    const passwordInput = document.getElementById("password");
    const togglePasswordBtn = document.getElementById("togglePasswordBtn");
    const togglePasswordIcon = document.getElementById("togglePasswordIcon");
    const demoCard = document.getElementById("quickDemoCard");
    const demoFilledBadge = document.getElementById("demoFilledBadge");
    const alertBox = document.getElementById("loginAlert");
    const loginSubmitBtn = document.getElementById("loginSubmitBtn");
    const loginSpinner = document.getElementById("loginSpinner");

    function showAlert(message, variant) {
      alertBox.className = "alert alert-" + (variant || "danger") + " border-0 rounded-3 py-2 px-3 small mb-3";
      alertBox.textContent = message;
      alertBox.classList.remove("d-none");
    }

    function hideAlert() {
      alertBox.classList.add("d-none");
      alertBox.textContent = "";
    }

    // Show / Hide Password Toggle
    if (togglePasswordBtn && passwordInput) {
      togglePasswordBtn.addEventListener("click", function () {
        const isHidden = passwordInput.type === "password";
        passwordInput.type = isHidden ? "text" : "password";
        togglePasswordBtn.setAttribute(
          "aria-label",
          isHidden ? "Hide password" : "Show password"
        );
        if (togglePasswordIcon) {
          togglePasswordIcon.className = isHidden ? "bi bi-eye-slash" : "bi bi-eye";
        }
      });
    }

    // Quick Demo Login Card: autofills fields ONLY (never auto-submits)
    if (demoCard) {
      demoCard.addEventListener("click", function () {
        const demoUserId = demoCard.dataset.demoId || "";
        const demoPassword = demoCard.dataset.demoPassword || "";

        userIdInput.value = demoUserId;
        passwordInput.value = demoPassword;
        hideAlert();

        demoCard.classList.add("is-filled");
        if (demoFilledBadge) {
          demoFilledBadge.classList.remove("d-none");
        }
        loginSubmitBtn.focus();
      });
    }

    // Login Form Submit
    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      hideAlert();

      const userId = (userIdInput.value || "").trim();
      const password = passwordInput.value || "";

      if (!userId || !password) {
        showAlert("Please enter both your User ID and Password.", "warning");
        return;
      }

      loginSubmitBtn.disabled = true;
      if (loginSpinner) loginSpinner.classList.remove("d-none");

      try {
        const result = await window.SFMSApi.auth.login({
          userId: userId,
          password: password,
          role: expectedRole,
        });

        window.SFMS.setSession({
          token: result.token,
          user: result.user,
        });

        window.location.href = window.SFMS.getRoleHomePath(result.user.role, true);
      } catch (error) {
        if (error instanceof TypeError) {
          showAlert(
            "Backend server is not reachable at " +
              window.SFMS.apiBaseUrl +
              ". Start the Spring Boot server to sign in.",
            "warning"
          );
        } else {
          showAlert(error.message || "Invalid credentials. Please try again.", "danger");
        }
      } finally {
        loginSubmitBtn.disabled = false;
        if (loginSpinner) loginSpinner.classList.add("d-none");
      }
    });
  });
})(window, document);
