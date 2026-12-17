/**
 * Shared Registration Page Controller (Student & Teacher)
 * Handles department population, password toggles, client validation,
 * and PENDING registration submission via /api/auth/register/*.
 */
(function (window, document) {
  document.addEventListener("DOMContentLoaded", async function () {
    const form = document.getElementById("registerForm");
    if (!form) return;

    const role = (form.dataset.role || "").toUpperCase();
    const alertBox = document.getElementById("registerAlert");
    const submitBtn = document.getElementById("registerSubmitBtn");
    const spinner = document.getElementById("registerSpinner");
    const deptSelect = document.getElementById("departmentId");

    function showAlert(message, variant, loginHref) {
      alertBox.className = "alert alert-" + (variant || "danger") + " border-0 rounded-3 py-2 px-3 small mb-3";
      alertBox.textContent = message;
      if (loginHref) {
        const link = document.createElement("a");
        link.href = loginHref;
        link.className = "alert-link ms-2";
        link.textContent = "Go to Login →";
        alertBox.appendChild(link);
      }
      alertBox.classList.remove("d-none");
    }

    function hideAlert() {
      alertBox.classList.add("d-none");
      alertBox.textContent = "";
    }

    // Wire show/hide password toggles
    document.querySelectorAll("[data-toggle-target]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        const target = document.getElementById(btn.dataset.toggleTarget);
        const icon = btn.querySelector("i");
        if (!target) return;
        const isHidden = target.type === "password";
        target.type = isHidden ? "text" : "password";
        btn.setAttribute("aria-label", isHidden ? "Hide password" : "Show password");
        if (icon) {
          icon.className = isHidden ? "bi bi-eye-slash" : "bi bi-eye";
        }
      });
    });

    // Load departments dynamically from backend
    try {
      const depts = await window.SFMSApi.departments.list();
      deptSelect.innerHTML = '<option value="">Select department...</option>';
      (depts || []).forEach(function (d) {
        const opt = document.createElement("option");
        opt.value = d.id;
        opt.textContent = d.name + " (" + d.code + ")";
        deptSelect.appendChild(opt);
      });
    } catch (err) {
      deptSelect.innerHTML = '<option value="">Unable to load departments</option>';
      showAlert(err.message || "Unable to load departments from server.", "danger");
    }

    form.addEventListener("submit", async function (event) {
      event.preventDefault();
      hideAlert();

      const fullName = (document.getElementById("fullName").value || "").trim();
      const userId = (document.getElementById("userId").value || "").trim().toUpperCase();
      const email = (document.getElementById("email").value || "").trim().toLowerCase();
      const phoneNumber = (document.getElementById("phoneNumber").value || "").trim();
      const departmentId = Number(deptSelect.value);
      const password = document.getElementById("password").value || "";
      const confirmPassword = document.getElementById("confirmPassword").value || "";
      const semesterEl = document.getElementById("semester");
      const semester = semesterEl ? Number(semesterEl.value) : null;

      if (!fullName || fullName.length < 2) {
        showAlert("Please enter your Full Name (at least 2 characters).", "warning");
        return;
      }
      if (!userId || !/^[A-Za-z0-9_-]{3,40}$/.test(userId)) {
        showAlert(
          (role === "TEACHER" ? "Employee ID" : "USN / Student ID") +
            " must be 3–40 characters using only letters, numbers, '-' or '_'.",
          "warning"
        );
        return;
      }
      if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        showAlert("Please enter a valid Email Address.", "warning");
        return;
      }
      if (!phoneNumber || !/^[+0-9()\s-]{7,25}$/.test(phoneNumber)) {
        showAlert("Please enter a valid Phone Number (7–25 digits/characters).", "warning");
        return;
      }
      if (!departmentId) {
        showAlert("Please select your Department.", "warning");
        return;
      }
      if (role === "STUDENT" && (!semester || semester < 1 || semester > 10)) {
        showAlert("Please select your current Semester.", "warning");
        return;
      }
      if (password.length < 6) {
        showAlert("Password must be at least 6 characters long.", "warning");
        return;
      }
      if (password !== confirmPassword) {
        showAlert("Password and Confirm Password do not match.", "warning");
        return;
      }

      submitBtn.disabled = true;
      if (spinner) spinner.classList.remove("d-none");

      try {
        let res;
        if (role === "STUDENT") {
          res = await window.SFMSApi.auth.registerStudent({
            userId: userId,
            fullName: fullName,
            email: email,
            password: password,
            confirmPassword: confirmPassword,
            departmentId: departmentId,
            semester: semester,
            rollNumber: userId,
            phoneNumber: phoneNumber,
          });
        } else {
          res = await window.SFMSApi.auth.registerTeacher({
            userId: userId,
            fullName: fullName,
            email: email,
            password: password,
            confirmPassword: confirmPassword,
            departmentId: departmentId,
            phoneNumber: phoneNumber,
          });
        }

        form.reset();
        const loginTarget = role === "TEACHER" ? "teacher-login.html" : "student-login.html";
        showAlert(
          (res && res.message) ||
            "Registration submitted successfully! Your account is pending Admin approval.",
          "success",
          loginTarget
        );
      } catch (err) {
        showAlert(err.message || "Registration failed. Please check your details.", "danger");
      } finally {
        submitBtn.disabled = false;
        if (spinner) spinner.classList.add("d-none");
      }
    });
  });
})(window, document);
