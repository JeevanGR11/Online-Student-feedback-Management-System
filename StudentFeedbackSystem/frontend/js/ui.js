/**
 * Shared UI Helpers (XSS escaping, Toast alerts, Star Rating widget, Mobile nav)
 */
(function (window, document) {
  function escapeHtml(value) {
    if (value === null || value === undefined) return "";
    return String(value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function showToast(message, variant) {
    let container = document.getElementById("sfmsToastContainer");
    if (!container) {
      container = document.createElement("div");
      container.id = "sfmsToastContainer";
      container.className = "toast-container position-fixed bottom-0 end-0 p-3";
      container.style.zIndex = "1090";
      document.body.appendChild(container);
    }

    const bgMap = {
      success: "bg-success-subtle text-success-emphasis border-success-subtle",
      danger: "bg-danger-subtle text-danger-emphasis border-danger-subtle",
      warning: "bg-warning-subtle text-warning-emphasis border-warning-subtle",
      info: "bg-primary-subtle text-primary-emphasis border-primary-subtle",
    };
    const styleClass = bgMap[variant] || bgMap.info;

    const toastEl = document.createElement("div");
    toastEl.className = "toast align-items-center border shadow-sm " + styleClass;
    toastEl.setAttribute("role", "alert");
    toastEl.innerHTML =
      '<div class="d-flex">' +
      '<div class="toast-body fw-medium">' +
      escapeHtml(message) +
      "</div>" +
      '<button type="button" class="btn-close me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button>' +
      "</div>";
    container.appendChild(toastEl);

    const bsToast = new window.bootstrap.Toast(toastEl, { delay: 3800 });
    bsToast.show();
    toastEl.addEventListener("hidden.bs.toast", function () {
      toastEl.remove();
    });
  }

  function renderStars(score) {
    const rounded = Math.round(Number(score) || 0);
    let html = '<span class="text-warning" aria-label="' + rounded + ' out of 5 stars">';
    for (let i = 1; i <= 5; i++) {
      html += i <= rounded ? '<i class="bi bi-star-fill"></i> ' : '<i class="bi bi-star text-muted opacity-50"></i> ';
    }
    html += "</span>";
    return html;
  }

  function initStarPicker(containerEl, initialValue, onChange) {
    if (!containerEl) return { setValue: function () {}, getValue: function () { return 0; } };
    let current = Number(initialValue) || 0;

    function paint(val) {
      const buttons = containerEl.querySelectorAll(".rating-star-btn");
      buttons.forEach(function (btn) {
        const starVal = Number(btn.dataset.value);
        const icon = btn.querySelector("i");
        if (starVal <= val) {
          btn.classList.add("is-active");
          if (icon) icon.className = "bi bi-star-fill";
        } else {
          btn.classList.remove("is-active");
          if (icon) icon.className = "bi bi-star";
        }
      });
    }

    containerEl.innerHTML = "";
    containerEl.className = "rating-stars";
    for (let i = 1; i <= 5; i++) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "rating-star-btn";
      btn.dataset.value = String(i);
      btn.setAttribute("aria-label", i + " star" + (i > 1 ? "s" : ""));
      btn.innerHTML = '<i class="bi bi-star"></i>';
      btn.addEventListener("click", function () {
        current = i;
        paint(current);
        if (typeof onChange === "function") onChange(current);
      });
      containerEl.appendChild(btn);
    }
    paint(current);

    return {
      setValue: function (v) {
        current = Number(v) || 0;
        paint(current);
      },
      getValue: function () {
        return current;
      },
    };
  }

  function setupSectionNav(navSelector, sectionSelector, activeClass) {
    const navButtons = document.querySelectorAll(navSelector);
    const sections = document.querySelectorAll(sectionSelector);

    function activate(targetId) {
      sections.forEach(function (sec) {
        sec.classList.toggle("d-none", sec.id !== targetId);
      });
      navButtons.forEach(function (btn) {
        const isMatch = btn.dataset.section === targetId;
        btn.classList.toggle(activeClass, isMatch);
      });
    }

    navButtons.forEach(function (btn) {
      btn.addEventListener("click", function () {
        const targetId = btn.dataset.section;
        if (targetId) activate(targetId);
        const offcanvasEl = btn.closest(".offcanvas");
        if (offcanvasEl && window.bootstrap) {
          const instance = window.bootstrap.Offcanvas.getInstance(offcanvasEl);
          if (instance) instance.hide();
        }
      });
    });

    return { activate };
  }

  window.SFMSUI = {
    escapeHtml,
    showToast,
    renderStars,
    initStarPicker,
    setupSectionNav,
  };
})(window, document);
