/**
 * Student Dashboard Controller (Phase 2)
 * Manages navigation, topbar notifications & avatar, 4 overview KPIs,
 * My Subjects cards, interactive 1-5 star Feedback Form, Feedback History, and Profile.
 */
(function (window, document) {
  document.addEventListener("DOMContentLoaded", async function () {
    const session = window.SFMS.requireRole("STUDENT");
    if (!session) return;

    const { escapeHtml, showToast, renderStars, initStarPicker, setupSectionNav } = window.SFMSUI;
    const nav = setupSectionNav(".sidebar-nav-link", ".dashboard-section", "active--student");

    ["logoutBtnSidebar", "logoutBtnMobile", "logoutBtnTop"].forEach(function (id) {
      const btn = document.getElementById(id);
      if (btn) {
        btn.addEventListener("click", function () {
          window.SFMS.logout();
        });
      }
    });

    const quickGoSubmitBtn = document.getElementById("quickGoSubmitBtn");
    if (quickGoSubmitBtn) {
      quickGoSubmitBtn.addEventListener("click", function () {
        nav.activate("submitFeedbackSection");
      });
    }

    const viewAllSubjectsBtn = document.getElementById("viewAllSubjectsBtn");
    if (viewAllSubjectsBtn) {
      viewAllSubjectsBtn.addEventListener("click", function () {
        nav.activate("subjectsSection");
      });
    }

    const topProfileBtn = document.getElementById("topProfileBtn");
    if (topProfileBtn) {
      topProfileBtn.addEventListener("click", function () {
        nav.activate("profileSection");
      });
    }

    let dashboardData = {
      profile: {},
      assignments: [],
      history: [],
      averageSubmittedRating: 0,
      currentCycle: "FALL-2026",
    };

    function getInitials(name) {
      const parts = String(name || "Student").trim().split(/\s+/).filter(Boolean);
      if (!parts.length) return "ST";
      if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }

    // Interactive 5-star pickers with numeric value pills
    let overallManualOverride = false;
    const pickers = {};

    function setPillValue(pillId, val) {
      const el = document.getElementById(pillId);
      if (el) el.textContent = (Number(val) || 0) + " / 5";
    }

    function updateReviewSummary() {
      const summaryEl = document.getElementById("feedbackReviewText");
      if (!summaryEl) return;
      const subOpt = subjectSelect.options[subjectSelect.selectedIndex];
      const tchOpt = teacherSelect.options[teacherSelect.selectedIndex];
      const subLabel = subjectSelect.value && subOpt ? subOpt.textContent : "None";
      const tchLabel = teacherSelect.value && tchOpt ? tchOpt.textContent : "None";
      const anon = document.getElementById("feedbackAnonymous").checked ? "Anonymous" : "Identified";
      summaryEl.textContent =
        "Subject: " + subLabel +
        " | Teacher: " + tchLabel +
        " | Ratings (TQ/CM/SK/CI/Overall): " +
        pickers.teachingQuality.getValue() + "/" +
        pickers.communication.getValue() + "/" +
        pickers.subjectKnowledge.getValue() + "/" +
        pickers.interaction.getValue() + "/" +
        pickers.overall.getValue() +
        " | Mode: " + anon;
    }

    function syncOverallSuggestion() {
      if (!overallManualOverride) {
        const vals = [
          pickers.teachingQuality.getValue(),
          pickers.communication.getValue(),
          pickers.subjectKnowledge.getValue(),
          pickers.interaction.getValue(),
        ].filter(function (v) { return v > 0; });
        if (vals.length === 4) {
          const avg = Math.round(vals.reduce(function (a, b) { return a + b; }, 0) / 4);
          pickers.overall.setValue(avg);
          setPillValue("valOverall", avg);
        }
      }
      updateReviewSummary();
    }

    pickers.teachingQuality = initStarPicker(document.getElementById("pickerTeachingQuality"), 0, function (v) {
      setPillValue("valTeachingQuality", v);
      syncOverallSuggestion();
    });
    pickers.communication = initStarPicker(document.getElementById("pickerCommunication"), 0, function (v) {
      setPillValue("valCommunication", v);
      syncOverallSuggestion();
    });
    pickers.subjectKnowledge = initStarPicker(document.getElementById("pickerSubjectKnowledge"), 0, function (v) {
      setPillValue("valSubjectKnowledge", v);
      syncOverallSuggestion();
    });
    pickers.interaction = initStarPicker(document.getElementById("pickerInteraction"), 0, function (v) {
      setPillValue("valInteraction", v);
      syncOverallSuggestion();
    });
    pickers.overall = initStarPicker(document.getElementById("pickerOverall"), 0, function (v) {
      overallManualOverride = true;
      setPillValue("valOverall", v);
      updateReviewSummary();
    });

    const subjectSelect = document.getElementById("feedbackSubjectSelect");
    const teacherSelect = document.getElementById("feedbackTeacherSelect");
    const feedbackForm = document.getElementById("feedbackForm");
    const feedbackFormAlert = document.getElementById("feedbackFormAlert");

    function setFormAlert(msg, type) {
      if (!msg) {
        feedbackFormAlert.className = "d-none";
        feedbackFormAlert.textContent = "";
        return;
      }
      feedbackFormAlert.className = "alert alert-" + (type || "danger") + " border-0 rounded-3 small mb-3";
      feedbackFormAlert.textContent = msg;
    }

    function resetFeedbackForm() {
      feedbackForm.reset();
      document.getElementById("feedbackAnonymous").checked = true;
      overallManualOverride = false;
      Object.keys(pickers).forEach(function (k) { pickers[k].setValue(0); });
      ["valTeachingQuality", "valCommunication", "valSubjectKnowledge", "valInteraction", "valOverall"].forEach(function (id) {
        setPillValue(id, 0);
      });
      populateTeacherSelect("");
      setFormAlert("");
      updateReviewSummary();
    }

    document.getElementById("resetFeedbackBtn").addEventListener("click", resetFeedbackForm);

    function openFeedbackForPair(subjectId, teacherId) {
      resetFeedbackForm();
      subjectSelect.value = String(subjectId);
      populateTeacherSelect(String(subjectId));
      teacherSelect.value = String(teacherId);
      updateReviewSummary();
      nav.activate("submitFeedbackSection");
    }

    function populateSubjectSelect() {
      const seenSubjects = new Map();
      dashboardData.assignments.forEach(function (a) {
        if (!seenSubjects.has(a.subjectId)) {
          seenSubjects.set(a.subjectId, a);
        }
      });

      subjectSelect.innerHTML = '<option value="">Choose a subject...</option>';
      seenSubjects.forEach(function (a) {
        const opt = document.createElement("option");
        opt.value = String(a.subjectId);
        opt.textContent = a.subjectCode + " - " + a.subjectName;
        subjectSelect.appendChild(opt);
      });
    }

    function populateTeacherSelect(selectedSubjectId) {
      teacherSelect.innerHTML = '<option value="">Choose a teacher...</option>';
      if (!selectedSubjectId) return;

      const matching = dashboardData.assignments.filter(function (a) {
        return String(a.subjectId) === String(selectedSubjectId);
      });

      matching.forEach(function (a) {
        const opt = document.createElement("option");
        opt.value = String(a.teacherId);
        opt.textContent = a.teacherName + (a.submitted ? " (Already Submitted)" : "");
        opt.disabled = Boolean(a.submitted);
        teacherSelect.appendChild(opt);
      });

      if (matching.length === 1 && !matching[0].submitted) {
        teacherSelect.value = String(matching[0].teacherId);
      }
    }

    subjectSelect.addEventListener("change", function () {
      populateTeacherSelect(subjectSelect.value);
      updateReviewSummary();
    });
    teacherSelect.addEventListener("change", updateReviewSummary);
    document.getElementById("feedbackAnonymous").addEventListener("change", updateReviewSummary);

    function renderProfile() {
      const p = dashboardData.profile || {};
      const fullName = p.fullName || session.user.fullName || "Student";
      const userId = p.userId || session.user.userId || "";
      const initials = getInitials(fullName);

      document.getElementById("welcomeHeading").textContent = "Welcome, " + fullName;
      document.getElementById("bannerGreeting").textContent = "Welcome back, " + fullName + "!";
      document.getElementById("studentMetaLine").textContent =
        userId + " · " + (p.departmentName || "Department") + " · Semester " + (p.semester || "-");
      document.getElementById("cycleBadge").innerHTML =
        '<i class="bi bi-calendar2-check"></i> Cycle: ' + escapeHtml(dashboardData.currentCycle);

      document.getElementById("studentAvatarInitials").textContent = initials;
      document.getElementById("profileAvatarCircle").textContent = initials;
      document.getElementById("topStudentName").textContent = fullName;
      document.getElementById("profileFullName").textContent = fullName;
      document.getElementById("profileUserId").textContent = "Student ID / USN: " + userId + " / " + (p.rollNumber || "-");

      const fields = [
        { label: "Student Name", value: fullName },
        { label: "Student ID / USN", value: userId + " / " + (p.rollNumber || "-") },
        { label: "Department", value: p.departmentName || "-" },
        { label: "Semester", value: "Semester " + (p.semester || "-") },
        { label: "Email Address", value: p.email || session.user.email || "-" },
        { label: "Phone Number", value: p.phoneNumber || "-" },
      ];

      document.getElementById("profileDetailsGrid").innerHTML = fields
        .map(function (f) {
          return (
            '<div class="col-sm-6">' +
            '<div class="soft-gray-card h-100">' +
            '<div class="small text-muted">' + escapeHtml(f.label) + "</div>" +
            '<div class="fw-semibold text-dark mt-1">' + escapeHtml(f.value) + "</div>" +
            "</div></div>"
          );
        })
        .join("");
    }

    function renderNotifications(pendingList) {
      const badge = document.getElementById("notificationCountBadge");
      const summaryPill = document.getElementById("notificationSummaryPill");
      const listEl = document.getElementById("notificationList");

      summaryPill.textContent = pendingList.length + " pending";
      if (pendingList.length > 0) {
        badge.textContent = String(pendingList.length);
        badge.classList.remove("d-none");
        listEl.innerHTML = pendingList
          .map(function (a) {
            return (
              '<button type="button" class="btn btn-light w-100 text-start border rounded-3 mb-2 p-2 js-notif-eval" ' +
              'data-subject="' + a.subjectId + '" data-teacher="' + a.teacherId + '">' +
              '<div class="fw-semibold text-dark small">' + escapeHtml(a.subjectCode) + " · " + escapeHtml(a.subjectName) + "</div>" +
              '<div class="text-muted" style="font-size:0.75rem;">Pending feedback for ' + escapeHtml(a.teacherName) + "</div>" +
              "</button>"
            );
          })
          .join("");
        listEl.querySelectorAll(".js-notif-eval").forEach(function (btn) {
          btn.addEventListener("click", function () {
            openFeedbackForPair(btn.dataset.subject, btn.dataset.teacher);
          });
        });
      } else {
        badge.classList.add("d-none");
        listEl.innerHTML = '<div class="text-success small fw-medium py-2"><i class="bi bi-check-circle me-1"></i>All assigned evaluations are completed!</div>';
      }
    }

    function renderStatsAndTables() {
      const assignments = dashboardData.assignments || [];
      const history = dashboardData.history || [];
      const total = assignments.length;
      const submittedCount = assignments.filter(function (a) { return a.submitted; }).length;
      const pendingList = assignments.filter(function (a) { return !a.submitted; });
      const pendingCount = pendingList.length;

      let avgRating = Number(dashboardData.averageSubmittedRating || 0);
      if (!avgRating && history.length) {
        avgRating =
          history.reduce(function (sum, item) { return sum + Number(item.overallRating || 0); }, 0) /
          history.length;
      }

      document.getElementById("statEnrolledCount").textContent = String(total);
      document.getElementById("statPendingCount").textContent = String(pendingCount);
      document.getElementById("statSubmittedCount").textContent = String(submittedCount);
      document.getElementById("statAvgRating").textContent = avgRating > 0 ? avgRating.toFixed(1) : "0.0";
      document.getElementById("subjectsTotalBadge").textContent = total + " Subject" + (total === 1 ? "" : "s");

      renderNotifications(pendingList);

      // Overview table
      const tbody = document.getElementById("overviewPendingTableBody");
      if (!assignments.length) {
        tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No enrolled subject-teacher assignments found.</td></tr>';
      } else {
        tbody.innerHTML = assignments
          .map(function (a) {
            const statusBadge = a.submitted
              ? '<span class="badge rounded-pill" style="background-color:#ccfbf1;color:#0f766e;"><i class="bi bi-check-circle me-1"></i>Submitted</span>'
              : '<span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;"><i class="bi bi-clock me-1"></i>Pending</span>';

            const actionBtn = a.submitted
              ? '<button type="button" class="btn btn-sm btn-soft-back" disabled>Submitted</button>'
              : '<button type="button" class="btn btn-sm btn-student btn-portal js-eval-btn" data-subject="' +
                a.subjectId +
                '" data-teacher="' +
                a.teacherId +
                '">Give Feedback</button>';

            return (
              "<tr>" +
              '<td><div class="fw-semibold text-dark">' + escapeHtml(a.subjectName) + '</div><small class="text-muted">' + escapeHtml(a.subjectCode) + "</small></td>" +
              "<td>" + escapeHtml(a.departmentName || "-") + "</td>" +
              '<td><div class="fw-medium">' + escapeHtml(a.teacherName) + '</div><small class="text-muted">' + escapeHtml(a.teacherDesignation || "Faculty") + "</small></td>" +
              "<td>" + statusBadge + "</td>" +
              '<td class="text-end">' + actionBtn + "</td>" +
              "</tr>"
            );
          })
          .join("");
      }

      // My Subjects cards
      const grid = document.getElementById("subjectCardsGrid");
      if (!assignments.length) {
        grid.innerHTML = '<div class="col-12 text-center text-muted py-4">No subjects available.</div>';
      } else {
        grid.innerHTML = assignments
          .map(function (a) {
            return (
              '<div class="col-12 col-md-6 col-xl-4">' +
              '<div class="stat-card d-flex flex-column justify-content-between">' +
              "<div>" +
              '<div class="d-flex justify-content-between align-items-start gap-2 mb-2">' +
              '<span class="badge rounded-pill" style="background-color:#eef5ff;color:#1d4ed8;">' + escapeHtml(a.subjectCode) + "</span>" +
              (a.submitted
                ? '<span class="badge rounded-pill" style="background-color:#ccfbf1;color:#0f766e;"><i class="bi bi-check-circle me-1"></i>Submitted</span>'
                : '<span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;"><i class="bi bi-clock me-1"></i>Pending</span>') +
              "</div>" +
              '<h3 class="h6 fw-bold text-dark mb-1">' + escapeHtml(a.subjectName) + "</h3>" +
              '<p class="small text-muted mb-3">' + escapeHtml(a.departmentName || "") + " · Credits: " + escapeHtml(a.credits || 3) + "</p>" +
              '<div class="soft-gray-card mb-3 p-2 px-3">' +
              '<div class="small fw-semibold text-dark"><i class="bi bi-person-workspace me-1 text-primary"></i>' + escapeHtml(a.teacherName) + "</div>" +
              '<div class="small text-muted">' + escapeHtml(a.teacherDesignation || "Faculty") + "</div>" +
              '<div class="small text-muted">' + escapeHtml(a.teacherEmail || "") + "</div>" +
              "</div>" +
              "</div>" +
              (a.submitted
                ? '<button type="button" class="btn btn-soft-back btn-sm w-100" disabled>Already Submitted for Cycle</button>'
                : '<button type="button" class="btn btn-portal btn-student btn-sm w-100 js-eval-btn" data-subject="' + a.subjectId + '" data-teacher="' + a.teacherId + '"><i class="bi bi-pencil-square"></i> Give Feedback</button>') +
              "</div></div>"
            );
          })
          .join("");
      }

      document.querySelectorAll(".js-eval-btn").forEach(function (btn) {
        btn.addEventListener("click", function () {
          openFeedbackForPair(btn.dataset.subject, btn.dataset.teacher);
        });
      });

      // Feedback History table
      const historyBody = document.getElementById("historyTableBody");
      if (!history.length) {
        historyBody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">You have not submitted any feedback yet.</td></tr>';
      } else {
        historyBody.innerHTML = history
          .map(function (h) {
            const anonBadge = h.anonymous
              ? '<span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;"><i class="bi bi-incognito me-1"></i>Anonymous</span>'
              : '<span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;"><i class="bi bi-person-check me-1"></i>Identified</span>';

            return (
              "<tr>" +
              '<td><div class="fw-semibold">' + escapeHtml(h.subjectName) + '</div><small class="text-muted">' + escapeHtml(h.subjectCode) + "</small></td>" +
              "<td>" + escapeHtml(h.teacherName) + "</td>" +
              '<td><span class="small text-secondary">' +
              h.teachingQualityRating + " / " + h.communicationRating + " / " + h.subjectKnowledgeRating + " / " + h.interactionRating +
              "</span></td>" +
              "<td>" + renderStars(h.overallRating) + ' <span class="small fw-semibold">(' + h.overallRating + "/5)</span></td>" +
              '<td style="max-width:240px;"><span class="small text-secondary">' + escapeHtml(h.comments) + "</span></td>" +
              "<td>" + anonBadge + "</td>" +
              '<td class="small text-muted">' + escapeHtml((h.createdAt || "").slice(0, 10)) + "</td>" +
              "</tr>"
            );
          })
          .join("");
      }
    }

    async function loadDashboard() {
      const loadingBar = document.getElementById("studentLoadingBar");
      const alertBox = document.getElementById("studentAlert");
      if (loadingBar) loadingBar.classList.remove("d-none");
      alertBox.className = "d-none";

      try {
        const data = await window.SFMSApi.student.getDashboard();
        dashboardData = data;
        renderProfile();
        populateSubjectSelect();
        renderStatsAndTables();
      } catch (err) {
        alertBox.className = "alert alert-danger border-0 rounded-3 small mb-3 d-flex align-items-center justify-content-between";
        alertBox.innerHTML =
          '<span><i class="bi bi-exclamation-triangle me-2"></i>' +
          escapeHtml(err.message || "Failed to load student dashboard.") +
          '</span><button type="button" id="retryLoadBtn" class="btn btn-sm btn-soft-back">Retry</button>';
        const retryBtn = document.getElementById("retryLoadBtn");
        if (retryBtn) retryBtn.addEventListener("click", loadDashboard);
      } finally {
        if (loadingBar) loadingBar.classList.add("d-none");
      }
    }

    feedbackForm.addEventListener("submit", async function (event) {
      event.preventDefault();
      setFormAlert("");

      const subjectId = Number(subjectSelect.value);
      const teacherId = Number(teacherSelect.value);
      const teachingQualityRating = pickers.teachingQuality.getValue();
      const communicationRating = pickers.communication.getValue();
      const subjectKnowledgeRating = pickers.subjectKnowledge.getValue();
      const interactionRating = pickers.interaction.getValue();
      const overallRating = pickers.overall.getValue();
      const comments = (document.getElementById("feedbackComments").value || "").trim();
      const anonymous = document.getElementById("feedbackAnonymous").checked;

      if (!subjectId || !teacherId) {
        setFormAlert("Please select both a subject and a teacher.", "warning");
        return;
      }
      if (!teachingQualityRating || !communicationRating || !subjectKnowledgeRating || !interactionRating || !overallRating) {
        setFormAlert("Please provide 1 to 5 star ratings for all categories and overall rating.", "warning");
        return;
      }
      if (comments.length < 5) {
        setFormAlert("Please enter at least 5 characters in written comments.", "warning");
        return;
      }

      const duplicate = (dashboardData.assignments || []).some(function (a) {
        return a.subjectId === subjectId && a.teacherId === teacherId && a.submitted;
      });
      if (duplicate) {
        setFormAlert("You have already submitted feedback for this teacher and subject in the current evaluation cycle.", "warning");
        return;
      }

      const btn = document.getElementById("submitFeedbackBtn");
      const spinner = document.getElementById("submitFeedbackSpinner");
      btn.disabled = true;
      if (spinner) spinner.classList.remove("d-none");

      try {
        await window.SFMSApi.student.submitFeedback({
          subjectId,
          teacherId,
          teachingQualityRating,
          communicationRating,
          subjectKnowledgeRating,
          interactionRating,
          overallRating,
          comments,
          anonymous,
        });
        showToast("Feedback submitted successfully! Dashboard metrics updated.", "success");
        resetFeedbackForm();
        await loadDashboard();
        setFormAlert("Your feedback has been recorded for this evaluation cycle.", "success");
        nav.activate("historySection");
      } catch (err) {
        setFormAlert(err.message || "Could not submit feedback.", "danger");
      } finally {
        btn.disabled = false;
        if (spinner) spinner.classList.add("d-none");
      }
    });

    await loadDashboard();
  });
})(window, document);
