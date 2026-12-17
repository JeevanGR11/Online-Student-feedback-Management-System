/**
 * Admin Dashboard Controller (Phase 4)
 * Complete CRUD for Students, Teachers, Departments, Subjects, Assignments, Feedback,
 * plus Global Search, 6 Analytics Charts, Date-Filtered Reports + CSV Export, and Settings.
 */
(function (window, document) {
  document.addEventListener("DOMContentLoaded", async function () {
    const session = window.SFMS.requireRole("ADMIN");
    if (!session) return;

    const { escapeHtml, showToast, renderStars, setupSectionNav } = window.SFMSUI;
    const nav = setupSectionNav(".sidebar-nav-link", ".dashboard-section", "active--admin");

    ["logoutBtnSidebar", "logoutBtnMobile", "logoutBtnTop"].forEach(function (id) {
      const btn = document.getElementById(id);
      if (btn) {
        btn.addEventListener("click", function () {
          window.SFMS.logout();
        });
      }
    });

    const topProfileBtn = document.getElementById("topProfileBtn");
    if (topProfileBtn) {
      topProfileBtn.addEventListener("click", function () {
        nav.activate("settingsSection");
      });
    }

    const overviewGoFeedbackBtn = document.getElementById("overviewGoFeedbackBtn");
    if (overviewGoFeedbackBtn) {
      overviewGoFeedbackBtn.addEventListener("click", function () {
        nav.activate("allFeedbackSection");
      });
    }

    let state = {
      departments: [],
      teachers: [],
      students: [],
      subjects: [],
      assignments: [],
      feedbacks: [],
      usersManagement: { summary: {}, users: [] },
      departmentReports: [],
      teacherAnalytics: [],
      subjectAnalytics: [],
      monthlyAnalytics: [],
      ratingDistribution: {},
      overallAverageRating: 0,
      satisfactionPercentage: 0,
      studentParticipationPercentage: 0,
      participatingStudents: 0,
    };
    let charts = {};
    let pendingDeleteCallback = null;

    const deleteModalEl = document.getElementById("deleteConfirmModal");
    const deleteModal = deleteModalEl && window.bootstrap ? new window.bootstrap.Modal(deleteModalEl) : null;

    function confirmDelete(message, onConfirm) {
      if (!deleteModal) {
        onConfirm();
        return;
      }
      document.getElementById("deleteConfirmMessage").textContent = message;
      pendingDeleteCallback = onConfirm;
      deleteModal.show();
    }

    document.getElementById("confirmDeleteActionBtn").addEventListener("click", async function () {
      const cb = pendingDeleteCallback;
      pendingDeleteCallback = null;
      if (deleteModal) deleteModal.hide();
      if (typeof cb === "function") {
        try {
          await cb();
        } catch (err) {
          showToast(err.message || "Delete operation failed.", "danger");
        }
      }
    });

    function destroyChart(k) {
      if (charts[k]) {
        charts[k].destroy();
        charts[k] = null;
      }
    }

    function getInitials(name) {
      const parts = String(name || "Admin").trim().split(/\s+/).filter(Boolean);
      if (!parts.length) return "AD";
      if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }

    function renderProfileAndSystemInfo() {
      const u = session.user || {};
      const fullName = u.fullName || "System Administrator";
      const initials = getInitials(fullName);

      document.getElementById("welcomeHeading").textContent = "Welcome Admin, " + fullName;
      document.getElementById("adminMetaLine").textContent = (u.userId || "ADM001") + " · University Administration";
      document.getElementById("adminAvatarInitials").textContent = initials;
      document.getElementById("profileAvatarCircle").textContent = initials;
      document.getElementById("topAdminName").textContent = fullName;
      document.getElementById("profileFullName").textContent = fullName;
      document.getElementById("profileUserId").textContent = "Admin ID: " + (u.userId || "ADM001");

      const fields = [
        { label: "Full Name", value: fullName },
        { label: "Admin ID", value: u.userId || "ADM001" },
        { label: "Email Address", value: u.email || "admin@university.edu" },
        { label: "Role & Permissions", value: "ROLE_ADMIN (Full Access)" },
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

      document.getElementById("systemInfoList").innerHTML =
        '<div><strong>Platform:</strong> Online Student Feedback Management System</div>' +
        '<div><strong>Evaluation Cycle:</strong> FALL-2026</div>' +
        '<div><strong>Active Records:</strong> ' +
        state.students.length + " Students, " +
        state.teachers.length + " Teachers, " +
        state.departments.length + " Departments, " +
        state.subjects.length + " Subjects, " +
        state.feedbacks.length + " Submissions</div>" +
        '<div><strong>Security:</strong> Spring Security + JWT + BCrypt Password Hashing</div>';
    }

    function populateDepartmentSelects() {
      const deptOpts = state.departments
        .map(function (d) { return '<option value="' + d.id + '">' + escapeHtml(d.name) + " (" + escapeHtml(d.code) + ")</option>"; })
        .join("");
      document.getElementById("teacherDepartment").innerHTML = deptOpts;
      document.getElementById("studentDepartment").innerHTML = deptOpts;
      document.getElementById("subjectDepartment").innerHTML = deptOpts;

      const filterByNameOpts =
        '<option value="ALL">All Departments</option>' +
        state.departments
          .map(function (d) { return '<option value="' + escapeHtml(d.name) + '">' + escapeHtml(d.name) + "</option>"; })
          .join("");
      document.getElementById("studentFilterDept").innerHTML = filterByNameOpts;
      document.getElementById("teacherFilterDept").innerHTML = filterByNameOpts;
      document.getElementById("subjectFilterDept").innerHTML = filterByNameOpts;
      document.getElementById("adminFeedbackDeptFilter").innerHTML = filterByNameOpts;

      document.getElementById("adminFeedbackTeacherFilter").innerHTML =
        '<option value="ALL">All Teachers</option>' +
        state.teachers
          .map(function (t) { return '<option value="' + escapeHtml(t.fullName) + '">' + escapeHtml(t.fullName) + "</option>"; })
          .join("");

      document.getElementById("adminFeedbackSubjectFilter").innerHTML =
        '<option value="ALL">All Subjects</option>' +
        state.subjects
          .map(function (s) { return '<option value="' + escapeHtml(s.code) + '">' + escapeHtml(s.code) + " - " + escapeHtml(s.name) + "</option>"; })
          .join("");

      const cycles = Array.from(new Set(
        state.feedbacks.map(function (f) { return f.evaluationCycle; }).filter(Boolean)
      ));
      document.getElementById("adminFeedbackCycleFilter").innerHTML =
        '<option value="ALL">All Cycles</option>' +
        cycles.map(function (c) { return '<option value="' + escapeHtml(c) + '">' + escapeHtml(c) + "</option>"; }).join("");
    }

    function renderOverviewSummary() {
      const recentWrap = document.getElementById("overviewRecentActivity");
      const recentFeedbacks = (state.feedbacks || []).slice(0, 4);
      if (!recentFeedbacks.length) {
        recentWrap.innerHTML = '<div class="text-muted small py-3">No recent feedback activity yet.</div>';
      } else {
        recentWrap.innerHTML = recentFeedbacks
          .map(function (f) {
            return (
              '<div class="soft-gray-card p-3">' +
              '<div class="d-flex justify-content-between align-items-center mb-1">' +
              '<span class="small fw-bold text-dark">' + escapeHtml(f.subjectCode) + " · " + escapeHtml(f.subjectName) + "</span>" +
              '<span class="small">' + renderStars(f.overallRating) + "</span>" +
              "</div>" +
              '<div class="small text-secondary">Faculty: ' + escapeHtml(f.teacherName) + " · " + (f.anonymous ? "Anonymous" : escapeHtml(f.studentName)) + "</div>" +
              '<div class="text-muted mt-1" style="font-size:0.75rem;">Submitted ' + escapeHtml((f.createdAt || "").slice(0, 10)) + "</div>" +
              "</div>"
            );
          })
          .join("");
      }

      document.getElementById("overviewFeedbackSummaryGrid").innerHTML =
        '<div class="col-4"><div class="soft-gray-card text-center p-2">' +
        '<div class="small text-muted">Avg Rating</div>' +
        '<div class="fw-bold text-dark">' + Number(state.overallAverageRating || 0).toFixed(2) + "</div>" +
        "</div></div>" +
        '<div class="col-4"><div class="soft-gray-card text-center p-2">' +
        '<div class="small text-muted">Satisfaction</div>' +
        '<div class="fw-bold" style="color:#0d9488;">' + Math.round(state.satisfactionPercentage || 0) + "%</div>" +
        "</div></div>" +
        '<div class="col-4"><div class="soft-gray-card text-center p-2">' +
        '<div class="small text-muted">Participation</div>' +
        '<div class="fw-bold" style="color:#6d28d9;">' + Math.round(state.studentParticipationPercentage || 0) + "%</div>" +
        "</div></div>";

      // Notifications
      const badge = document.getElementById("notificationCountBadge");
      const summaryPill = document.getElementById("notificationSummaryPill");
      const listEl = document.getElementById("notificationList");
      summaryPill.textContent = state.feedbacks.length + " submissions";
      if (state.feedbacks.length > 0) {
        badge.textContent = String(Math.min(state.feedbacks.length, 99));
        badge.classList.remove("d-none");
        listEl.innerHTML = state.feedbacks
          .slice(0, 3)
          .map(function (f) {
            return (
              '<button type="button" class="btn btn-light w-100 text-start border rounded-3 mb-2 p-2 js-notif-fb">' +
              '<div class="d-flex justify-content-between"><span class="fw-semibold text-dark small">' + escapeHtml(f.subjectCode) + " · " + escapeHtml(f.teacherName) + '</span><span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;">' + f.overallRating + "/5</span></div>" +
              '<div class="text-muted" style="font-size:0.75rem;">' + escapeHtml((f.createdAt || "").slice(0, 10)) + "</div></button>"
            );
          })
          .join("");
        listEl.querySelectorAll(".js-notif-fb").forEach(function (b) {
          b.addEventListener("click", function () { nav.activate("allFeedbackSection"); });
        });
      } else {
        badge.classList.add("d-none");
        listEl.innerHTML = '<div class="text-muted small py-2">No submissions yet.</div>';
      }
    }

    function renderCharts() {
      if (!window.Chart) return;
      const depts = state.departmentReports || [];
      const dist = state.ratingDistribution || {};
      const tAnalytics = state.teacherAnalytics || [];
      const sAnalytics = state.subjectAnalytics || [];
      const mAnalytics = state.monthlyAnalytics || [];

      destroyChart("overviewSummary");
      charts.overviewSummary = new window.Chart(document.getElementById("overviewSummaryChart"), {
        type: "doughnut",
        data: {
          labels: ["5 Stars", "4 Stars", "3 Stars", "2 Stars", "1 Star"],
          datasets: [{
            data: [dist["5"] || 0, dist["4"] || 0, dist["3"] || 0, dist["2"] || 0, dist["1"] || 0],
            backgroundColor: ["#99f6e4", "#93c5fd", "#ddd6fe", "#fde68a", "#fecdd3"],
            borderWidth: 2,
            borderColor: "#ffffff",
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } },
      });

      destroyChart("analyticsDept");
      charts.analyticsDept = new window.Chart(document.getElementById("analyticsDeptChart"), {
        type: "bar",
        data: {
          labels: depts.map(function (d) { return d.departmentCode; }),
          datasets: [{
            label: "Avg Rating (1–5)",
            data: depts.map(function (d) { return d.averageRating || 0; }),
            backgroundColor: ["#c4b5fd", "#93c5fd", "#99f6e4", "#bae6fd"],
            borderRadius: 10,
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } } }, plugins: { legend: { display: false } } },
      });

      destroyChart("analyticsTeacher");
      charts.analyticsTeacher = new window.Chart(document.getElementById("analyticsTeacherChart"), {
        type: "bar",
        data: {
          labels: tAnalytics.map(function (t) { return t.teacherName; }),
          datasets: [{
            label: "Avg Rating",
            data: tAnalytics.map(function (t) { return t.averageRating || 0; }),
            backgroundColor: "#a5b4fc",
            borderRadius: 10,
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } } }, plugins: { legend: { display: false } } },
      });

      destroyChart("analyticsSubject");
      charts.analyticsSubject = new window.Chart(document.getElementById("analyticsSubjectChart"), {
        type: "bar",
        data: {
          labels: sAnalytics.map(function (s) { return s.subjectCode; }),
          datasets: [{
            label: "Subject Rating",
            data: sAnalytics.map(function (s) { return s.averageRating || 0; }),
            backgroundColor: "#7dd3fc",
            borderRadius: 10,
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } } }, plugins: { legend: { display: false } } },
      });

      destroyChart("analyticsMonthly");
      charts.analyticsMonthly = new window.Chart(document.getElementById("analyticsMonthlyChart"), {
        type: "line",
        data: {
          labels: mAnalytics.map(function (m) { return m.month; }),
          datasets: [{
            label: "Submissions",
            data: mAnalytics.map(function (m) { return m.count; }),
            borderColor: "#6d28d9",
            backgroundColor: "rgba(196, 181, 253, 0.35)",
            fill: true,
            tension: 0.35,
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { stepSize: 1 }, grid: { color: "#f1f5f9" } } } },
      });

      destroyChart("analyticsParticipation");
      const partPct = Math.round(state.studentParticipationPercentage || 0);
      charts.analyticsParticipation = new window.Chart(document.getElementById("analyticsParticipationChart"), {
        type: "doughnut",
        data: {
          labels: ["Participated (" + partPct + "%)", "Pending (" + (100 - partPct) + "%)"],
          datasets: [{
            data: [partPct, Math.max(0, 100 - partPct)],
            backgroundColor: ["#99f6e4", "#e2e8f0"],
            borderWidth: 2,
            borderColor: "#ffffff",
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } },
      });

      destroyChart("analyticsSatisfaction");
      const satisfied = (dist["5"] || 0) + (dist["4"] || 0);
      const neutral = dist["3"] || 0;
      const low = (dist["2"] || 0) + (dist["1"] || 0);
      charts.analyticsSatisfaction = new window.Chart(document.getElementById("analyticsSatisfactionChart"), {
        type: "doughnut",
        data: {
          labels: ["Satisfied (4–5★)", "Neutral (3★)", "Needs Improvement (1–2★)"],
          datasets: [{
            data: [satisfied, neutral, low],
            backgroundColor: ["#a7f3d0", "#c4b5fd", "#fecdd3"],
            borderWidth: 2,
            borderColor: "#ffffff",
          }],
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } },
      });
    }

    function renderStatusQuickActions(userPk, status) {
      if (status === "PENDING") {
        return (
          '<button type="button" class="btn btn-sm btn-outline-success me-1 js-row-status-action" data-user-pk="' + userPk + '" data-action="approve">Approve</button>' +
          '<button type="button" class="btn btn-sm btn-outline-danger me-1 js-row-status-action" data-user-pk="' + userPk + '" data-action="reject">Reject</button>'
        );
      }
      if (status === "APPROVED") {
        return '<button type="button" class="btn btn-sm btn-outline-warning me-1 js-row-status-action" data-user-pk="' + userPk + '" data-action="deactivate">Deactivate</button>';
      }
      return '<button type="button" class="btn btn-sm btn-outline-success me-1 js-row-status-action" data-user-pk="' + userPk + '" data-action="activate">Activate</button>';
    }

    function renderStudentsTable() {
      const q = (document.getElementById("studentSearchInput").value || "").trim().toLowerCase();
      const dept = document.getElementById("studentFilterDept").value;
      const sem = document.getElementById("studentFilterSem").value;
      const statusFilter = document.getElementById("studentFilterStatus").value;

      const filtered = state.students.filter(function (s) {
        const matchQ = !q || [s.userId, s.fullName, s.email, s.rollNumber, s.phoneNumber].some(function (v) {
          return String(v || "").toLowerCase().includes(q);
        });
        const matchD = dept === "ALL" || s.departmentName === dept;
        const matchS = sem === "ALL" || String(s.semester) === sem;
        const matchSt = statusFilter === "ALL" || s.status === statusFilter;
        return matchQ && matchD && matchS && matchSt;
      });

      document.getElementById("studentsTableBody").innerHTML = filtered.length
        ? filtered
            .map(function (s) {
              return (
                "<tr>" +
                '<td class="fw-semibold">' + escapeHtml(s.userId) + '<div class="small text-muted">' + escapeHtml(s.rollNumber) + "</div></td>" +
                "<td>" + escapeHtml(s.fullName) + "</td>" +
                '<td class="small">' + escapeHtml(s.email) + "</td>" +
                '<td class="small">' + escapeHtml(s.phoneNumber || "-") + "</td>" +
                "<td>" + escapeHtml(s.departmentName) + "</td>" +
                "<td>Sem " + escapeHtml(s.semester) + "</td>" +
                "<td>" + formatStatusBadge(s.status) + "</td>" +
                '<td class="text-end text-nowrap">' +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-view-user-details" data-user-pk="' + s.userPk + '" title="View Complete Details"><i class="bi bi-eye"></i></button>' +
                renderStatusQuickActions(s.userPk, s.status) +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-edit-student" data-id="' + s.id + '">Edit</button>' +
                '<button type="button" class="btn btn-sm btn-outline-danger js-del-student" data-id="' + s.id + '" data-label="' + escapeHtml(s.fullName) + '">Delete</button>' +
                "</td></tr>"
              );
            })
            .join("")
        : '<tr><td colspan="8" class="text-center text-muted py-4">No students match the current search or filter.</td></tr>';
      bindStudentRowButtons();
    }

    function renderTeachersTable() {
      const q = (document.getElementById("teacherSearchInput").value || "").trim().toLowerCase();
      const dept = document.getElementById("teacherFilterDept").value;
      const statusFilter = document.getElementById("teacherFilterStatus").value;

      const filtered = state.teachers.filter(function (t) {
        const matchQ = !q || [t.userId, t.fullName, t.email, t.designation, t.phoneNumber].some(function (v) {
          return String(v || "").toLowerCase().includes(q);
        });
        const matchD = dept === "ALL" || t.departmentName === dept;
        const matchSt = statusFilter === "ALL" || t.status === statusFilter;
        return matchQ && matchD && matchSt;
      });

      document.getElementById("teachersTableBody").innerHTML = filtered.length
        ? filtered
            .map(function (t) {
              return (
                "<tr>" +
                '<td class="fw-semibold">' + escapeHtml(t.userId) + "</td>" +
                "<td>" + escapeHtml(t.fullName) + "</td>" +
                '<td class="small">' + escapeHtml(t.email) + "</td>" +
                '<td class="small">' + escapeHtml(t.phoneNumber || "-") + "</td>" +
                "<td>" + escapeHtml(t.departmentName) + "</td>" +
                "<td>" + escapeHtml(t.designation) + "</td>" +
                "<td>" + formatStatusBadge(t.status) + "</td>" +
                '<td class="text-end text-nowrap">' +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-view-user-details" data-user-pk="' + t.userPk + '" title="View Complete Details"><i class="bi bi-eye"></i></button>' +
                renderStatusQuickActions(t.userPk, t.status) +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-edit-teacher" data-id="' + t.id + '">Edit</button>' +
                '<button type="button" class="btn btn-sm btn-outline-danger js-del-teacher" data-id="' + t.id + '" data-label="' + escapeHtml(t.fullName) + '">Delete</button>' +
                "</td></tr>"
              );
            })
            .join("")
        : '<tr><td colspan="8" class="text-center text-muted py-4">No teachers match the current search or filter.</td></tr>';
      bindTeacherRowButtons();
    }

    function renderDepartmentsTable() {
      document.getElementById("departmentReportBody").innerHTML = state.departmentReports.length
        ? state.departmentReports
            .map(function (d) {
              return (
                "<tr>" +
                '<td class="fw-semibold">' + escapeHtml(d.departmentCode) + "</td>" +
                "<td>" + escapeHtml(d.departmentName) + "</td>" +
                "<td>" + d.studentCount + "</td>" +
                "<td>" + d.teacherCount + "</td>" +
                "<td>" + d.subjectCount + "</td>" +
                "<td>" + d.feedbackCount + "</td>" +
                '<td><span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;">' + Number(d.averageRating || 0).toFixed(2) + " / 5</span></td>" +
                '<td class="text-end">' +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-edit-dept" data-id="' + d.departmentId + '" data-code="' + escapeHtml(d.departmentCode) + '" data-name="' + escapeHtml(d.departmentName) + '">Edit</button>' +
                '<button type="button" class="btn btn-sm btn-outline-danger js-del-dept" data-id="' + d.departmentId + '" data-label="' + escapeHtml(d.departmentName) + '">Delete</button>' +
                "</td></tr>"
              );
            })
            .join("")
        : '<tr><td colspan="8" class="text-center text-muted py-4">No departments available.</td></tr>';
      bindDepartmentRowButtons();
    }

    function renderSubjectsTable() {
      const q = (document.getElementById("subjectSearchInput").value || "").trim().toLowerCase();
      const dept = document.getElementById("subjectFilterDept").value;

      const filtered = state.subjects.filter(function (sub) {
        const matchQ = !q || [sub.code, sub.name].some(function (v) { return String(v || "").toLowerCase().includes(q); });
        const matchD = dept === "ALL" || sub.departmentName === dept;
        return matchQ && matchD;
      });

      document.getElementById("subjectsTableBody").innerHTML = filtered.length
        ? filtered
            .map(function (sub) {
              return (
                "<tr>" +
                '<td class="fw-semibold">' + escapeHtml(sub.code) + "</td>" +
                "<td>" + escapeHtml(sub.name) + "</td>" +
                "<td>" + escapeHtml(sub.departmentName) + "</td>" +
                "<td>Sem " + escapeHtml(sub.semester) + "</td>" +
                "<td>" + escapeHtml(sub.credits) + "</td>" +
                '<td class="text-end">' +
                '<button type="button" class="btn btn-sm btn-soft-back me-1 js-edit-subject" data-id="' + sub.id + '">Edit</button>' +
                '<button type="button" class="btn btn-sm btn-outline-danger js-del-subject" data-id="' + sub.id + '" data-label="' + escapeHtml(sub.name) + '">Delete</button>' +
                "</td></tr>"
              );
            })
            .join("")
        : '<tr><td colspan="6" class="text-center text-muted py-4">No subjects match this search or filter.</td></tr>';
      bindSubjectRowButtons();
    }

    function renderAssignmentsTable() {
      document.getElementById("assignTeacherSelect").innerHTML = state.teachers
        .map(function (t) { return '<option value="' + t.id + '">' + escapeHtml(t.fullName) + " (" + escapeHtml(t.userId) + ")</option>"; })
        .join("");
      document.getElementById("assignSubjectSelect").innerHTML = state.subjects
        .map(function (s) { return '<option value="' + s.id + '">' + escapeHtml(s.code) + " - " + escapeHtml(s.name) + " (Sem " + s.semester + ")</option>"; })
        .join("");

      document.getElementById("assignmentsTableBody").innerHTML = state.assignments.length
        ? state.assignments
            .map(function (a) {
              return (
                "<tr>" +
                '<td class="fw-medium">' + escapeHtml(a.teacherName) + "</td>" +
                '<td><div class="fw-semibold">' + escapeHtml(a.subjectName) + '</div><small class="text-muted">' + escapeHtml(a.subjectCode) + "</small></td>" +
                "<td>" + escapeHtml(a.departmentName) + "</td>" +
                "<td>Sem " + escapeHtml(a.semester || "-") + "</td>" +
                '<td><span class="badge rounded-pill" style="background-color:#eef5ff;color:#1d4ed8;">' + escapeHtml(a.evaluationCycle) + "</span></td>" +
                '<td class="text-end"><button type="button" class="btn btn-sm btn-outline-danger js-del-assign" data-id="' + a.id + '" data-label="' + escapeHtml(a.subjectCode + " - " + a.teacherName) + '">Unassign</button></td>' +
                "</tr>"
              );
            })
            .join("")
        : '<tr><td colspan="6" class="text-center text-muted py-4">No teacher-subject assignments yet.</td></tr>';
      bindAssignmentRowButtons();
    }

    function getFilteredFeedbacks() {
      const deptFilter = document.getElementById("adminFeedbackDeptFilter").value;
      const teacherFilter = document.getElementById("adminFeedbackTeacherFilter").value;
      const subjectFilter = document.getElementById("adminFeedbackSubjectFilter").value;
      const cycleFilter = document.getElementById("adminFeedbackCycleFilter").value;
      const q = (document.getElementById("feedbackSearchInput").value || "").trim().toLowerCase();

      return state.feedbacks.filter(function (f) {
        const matchD = deptFilter === "ALL" || f.departmentName === deptFilter;
        const matchT = teacherFilter === "ALL" || f.teacherName === teacherFilter;
        const matchS = subjectFilter === "ALL" || f.subjectCode === subjectFilter;
        const matchC = cycleFilter === "ALL" || f.evaluationCycle === cycleFilter;
        const matchQ = !q || [f.subjectCode, f.subjectName, f.teacherName, f.comments].some(function (v) {
          return String(v || "").toLowerCase().includes(q);
        });
        return matchD && matchT && matchS && matchC && matchQ;
      });
    }

    function renderFeedbackTable() {
      const rows = getFilteredFeedbacks();

      document.getElementById("allFeedbackTableBody").innerHTML = rows.length
        ? rows
            .map(function (f) {
              const anonBadge = f.anonymous
                ? '<span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;"><i class="bi bi-incognito me-1"></i>Anonymous (Protected)</span>'
                : '<span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;">Identified: ' + escapeHtml(f.studentName) + "</span>";
              return (
                "<tr>" +
                '<td class="fw-semibold">#' + escapeHtml(f.id) + "</td>" +
                '<td><div class="fw-medium">' + escapeHtml(f.subjectName) + '</div><small class="text-muted">' + escapeHtml(f.subjectCode) + " · " + escapeHtml(f.departmentName) + "</small></td>" +
                "<td>" + escapeHtml(f.teacherName) + "</td>" +
                '<td><div>' + renderStars(f.overallRating) + ' <span class="small fw-semibold">(' + f.overallRating + '/5)</span></div><small class="text-muted">TQ:' + f.teachingQualityRating + " CM:" + f.communicationRating + " SK:" + f.subjectKnowledgeRating + " CI:" + f.interactionRating + "</small></td>" +
                '<td class="small" style="max-width:220px;">' + escapeHtml(f.comments) + "</td>" +
                '<td class="small text-muted">' + escapeHtml((f.createdAt || "").slice(0, 10)) + "</td>" +
                "<td>" + anonBadge + "</td>" +
                '<td class="text-end"><button type="button" class="btn btn-sm btn-outline-danger js-del-feedback" data-id="' + f.id + '">Delete</button></td>' +
                "</tr>"
              );
            })
            .join("")
        : '<tr><td colspan="8" class="text-center text-muted py-4">No feedback submissions match this filter.</td></tr>';
      bindFeedbackRowButtons();
    }

    function getDateFilteredFeedbacks() {
      const start = document.getElementById("reportStartDate").value;
      const end = document.getElementById("reportEndDate").value;
      return state.feedbacks.filter(function (f) {
        const d = (f.createdAt || "").slice(0, 10);
        if (start && d < start) return false;
        if (end && d > end) return false;
        return true;
      });
    }

    function renderReports() {
      const filteredFeedbacks = getDateFilteredFeedbacks();

      document.getElementById("reportFeedbackBody").innerHTML = filteredFeedbacks.length
        ? filteredFeedbacks
            .map(function (f) {
              return (
                "<tr>" +
                "<td>#" + f.id + "</td>" +
                "<td>" + escapeHtml((f.createdAt || "").slice(0, 10)) + "</td>" +
                "<td>" + escapeHtml(f.subjectCode + " - " + f.subjectName) + "</td>" +
                "<td>" + escapeHtml(f.teacherName) + "</td>" +
                "<td>" + f.overallRating + " / 5</td>" +
                "<td>" + (f.anonymous ? "Anonymous" : escapeHtml(f.studentName)) + "</td>" +
                "</tr>"
              );
            })
            .join("")
        : '<tr><td colspan="6" class="text-center text-muted py-4">No feedback in selected date range.</td></tr>';

      // Teacher report aggregated over date-filtered feedbacks
      document.getElementById("reportTeacherBody").innerHTML = state.teachers
        .map(function (t) {
          const tRows = filteredFeedbacks.filter(function (f) { return f.teacherName === t.fullName; });
          const avg = tRows.length ? (tRows.reduce(function (a, b) { return a + b.overallRating; }, 0) / tRows.length).toFixed(2) : "0.00";
          return (
            "<tr>" +
            '<td class="fw-medium">' + escapeHtml(t.fullName) + "</td>" +
            "<td>" + escapeHtml(t.departmentName) + "</td>" +
            "<td>" + tRows.length + "</td>" +
            '<td><span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;">' + avg + " / 5</span></td>" +
            "</tr>"
          );
        })
        .join("");

      // Department report aggregated over date-filtered feedbacks
      document.getElementById("reportDeptBody").innerHTML = state.departmentReports
        .map(function (d) {
          const dRows = filteredFeedbacks.filter(function (f) { return f.departmentName === d.departmentName; });
          const avg = dRows.length ? (dRows.reduce(function (a, b) { return a + b.overallRating; }, 0) / dRows.length).toFixed(2) : "0.00";
          return (
            "<tr>" +
            '<td class="fw-medium">' + escapeHtml(d.departmentName) + "</td>" +
            "<td>" + d.studentCount + "</td>" +
            "<td>" + d.teacherCount + "</td>" +
            "<td>" + dRows.length + "</td>" +
            '<td><span class="badge rounded-pill" style="background-color:#ede9fe;color:#5b21b6;">' + avg + " / 5</span></td>" +
            "</tr>"
          );
        })
        .join("");
    }

    function csvCell(v) {
      return '"' + String(v === null || v === undefined ? "" : v).replace(/"/g, '""') + '"';
    }

    function downloadCsv(filename, rows) {
      const csv = rows.map(function (r) { return r.map(csvCell).join(","); }).join("\n");
      const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast("Exported " + filename, "success");
    }

    document.getElementById("applyReportFilterBtn").addEventListener("click", renderReports);
    document.getElementById("resetReportFilterBtn").addEventListener("click", function () {
      document.getElementById("reportStartDate").value = "";
      document.getElementById("reportEndDate").value = "";
      renderReports();
    });

    document.getElementById("exportFeedbackCsvBtn").addEventListener("click", function () {
      const rows = [["Feedback ID", "Date", "Subject Code", "Subject Name", "Department", "Teacher", "TQ", "CM", "SK", "CI", "Overall", "Anonymous Status", "Comments"]];
      getDateFilteredFeedbacks().forEach(function (f) {
        rows.push([
          f.id,
          (f.createdAt || "").slice(0, 10),
          f.subjectCode,
          f.subjectName,
          f.departmentName,
          f.teacherName,
          f.teachingQualityRating,
          f.communicationRating,
          f.subjectKnowledgeRating,
          f.interactionRating,
          f.overallRating,
          f.anonymous ? "Anonymous" : "Identified",
          f.comments,
        ]);
      });
      downloadCsv("feedback-summary-report.csv", rows);
    });

    document.getElementById("exportFilteredFeedbackCsvBtn").addEventListener("click", function () {
      const rows = [["Feedback ID", "Cycle", "Date", "Subject Code", "Subject Name", "Department", "Teacher", "TQ", "CM", "SK", "CI", "Overall", "Anonymous Status", "Comments"]];
      getFilteredFeedbacks().forEach(function (f) {
        rows.push([
          f.id,
          f.evaluationCycle,
          (f.createdAt || "").slice(0, 10),
          f.subjectCode,
          f.subjectName,
          f.departmentName,
          f.teacherName,
          f.teachingQualityRating,
          f.communicationRating,
          f.subjectKnowledgeRating,
          f.interactionRating,
          f.overallRating,
          f.anonymous ? "Anonymous" : "Identified",
          f.comments,
        ]);
      });
      downloadCsv("filtered-feedback-report.csv", rows);
    });

    document.getElementById("exportTeacherCsvBtn").addEventListener("click", function () {
      const filtered = getDateFilteredFeedbacks();
      const rows = [["Teacher ID", "Teacher Name", "Department", "Designation", "Feedback Count", "Average Rating"]];
      state.teachers.forEach(function (t) {
        const tRows = filtered.filter(function (f) { return f.teacherName === t.fullName; });
        const avg = tRows.length ? (tRows.reduce(function (a, b) { return a + b.overallRating; }, 0) / tRows.length).toFixed(2) : "0.00";
        rows.push([t.userId, t.fullName, t.departmentName, t.designation, tRows.length, avg]);
      });
      downloadCsv("teacher-performance-report.csv", rows);
    });

    document.getElementById("exportDeptCsvBtn").addEventListener("click", function () {
      const filtered = getDateFilteredFeedbacks();
      const rows = [["Code", "Department Name", "Students", "Teachers", "Subjects", "Feedback Count", "Average Rating"]];
      state.departmentReports.forEach(function (d) {
        const dRows = filtered.filter(function (f) { return f.departmentName === d.departmentName; });
        const avg = dRows.length ? (dRows.reduce(function (a, b) { return a + b.overallRating; }, 0) / dRows.length).toFixed(2) : "0.00";
        rows.push([d.departmentCode, d.departmentName, d.studentCount, d.teacherCount, d.subjectCount, dRows.length, avg]);
      });
      downloadCsv("department-report.csv", rows);
    });

    // Global Search
    const globalSearchInput = document.getElementById("globalSearchInput");
    const globalSearchResults = document.getElementById("globalSearchResults");
    if (globalSearchInput && globalSearchResults) {
      globalSearchInput.addEventListener("input", function () {
        const q = (globalSearchInput.value || "").trim().toLowerCase();
        if (!q) {
          globalSearchResults.classList.add("d-none");
          globalSearchResults.classList.remove("show");
          return;
        }
        const matches = [];
        state.students.forEach(function (s) {
          if ((s.fullName + " " + s.userId).toLowerCase().includes(q)) {
            matches.push({ label: s.fullName + " (" + s.userId + ")", kind: "Student", section: "studentsSection" });
          }
        });
        state.teachers.forEach(function (t) {
          if ((t.fullName + " " + t.userId).toLowerCase().includes(q)) {
            matches.push({ label: t.fullName + " (" + t.userId + ")", kind: "Teacher", section: "teachersSection" });
          }
        });
        state.subjects.forEach(function (sub) {
          if ((sub.code + " " + sub.name).toLowerCase().includes(q)) {
            matches.push({ label: sub.code + " - " + sub.name, kind: "Subject", section: "subjectsSection" });
          }
        });

        if (!matches.length) {
          globalSearchResults.innerHTML = '<div class="small text-muted px-2 py-1">No matching records</div>';
        } else {
          globalSearchResults.innerHTML = matches
            .slice(0, 8)
            .map(function (m) {
              return (
                '<button type="button" class="dropdown-item rounded-2 small py-1 px-2 js-global-jump" data-section="' + m.section + '">' +
                '<span class="badge bg-light text-primary border me-2">' + escapeHtml(m.kind) + "</span>" +
                escapeHtml(m.label) +
                "</button>"
              );
            })
            .join("");
          globalSearchResults.querySelectorAll(".js-global-jump").forEach(function (btn) {
            btn.addEventListener("click", function () {
              nav.activate(btn.dataset.section);
              globalSearchResults.classList.add("d-none");
              globalSearchResults.classList.remove("show");
            });
          });
        }
        globalSearchResults.classList.remove("d-none");
        globalSearchResults.classList.add("show");
      });
    }

    // Search & filter listeners
    ["studentSearchInput", "studentFilterDept", "studentFilterSem", "studentFilterStatus"].forEach(function (id) {
      document.getElementById(id).addEventListener("input", renderStudentsTable);
      document.getElementById(id).addEventListener("change", renderStudentsTable);
    });
    ["teacherSearchInput", "teacherFilterDept", "teacherFilterStatus"].forEach(function (id) {
      document.getElementById(id).addEventListener("input", renderTeachersTable);
      document.getElementById(id).addEventListener("change", renderTeachersTable);
    });
    ["subjectSearchInput", "subjectFilterDept"].forEach(function (id) {
      document.getElementById(id).addEventListener("input", renderSubjectsTable);
      document.getElementById(id).addEventListener("change", renderSubjectsTable);
    });
    [
      "feedbackSearchInput",
      "adminFeedbackDeptFilter",
      "adminFeedbackTeacherFilter",
      "adminFeedbackSubjectFilter",
      "adminFeedbackCycleFilter",
    ].forEach(function (id) {
      document.getElementById(id).addEventListener("input", renderFeedbackTable);
      document.getElementById(id).addEventListener("change", renderFeedbackTable);
    });

    function bindStudentRowButtons() {
      document.querySelectorAll(".js-edit-student").forEach(function (btn) {
        btn.addEventListener("click", function () {
          const s = state.students.find(function (x) { return x.id === Number(btn.dataset.id); });
          if (!s) return;
          document.getElementById("studentEditId").value = s.id;
          document.getElementById("studentUserId").value = s.userId;
          document.getElementById("studentUserId").disabled = true;
          document.getElementById("studentFullName").value = s.fullName;
          document.getElementById("studentEmail").value = s.email;
          document.getElementById("studentPhoneNumber").value = s.phoneNumber || "";
          document.getElementById("studentPassword").value = "";
          document.getElementById("studentDepartment").value = s.departmentId;
          document.getElementById("studentSemester").value = s.semester;
          document.getElementById("studentRollNumber").value = s.rollNumber;
          document.getElementById("studentFormTitle").textContent = "Edit Student (" + s.userId + ")";
          document.getElementById("cancelStudentEditBtn").classList.remove("d-none");
        });
      });

      document.querySelectorAll("#studentsTableBody .js-view-user-details").forEach(function (btn) {
        btn.addEventListener("click", function () { openUserDetailsModal(btn.dataset.userPk); });
      });
      document.querySelectorAll("#studentsTableBody .js-row-status-action").forEach(function (btn) {
        btn.addEventListener("click", function () { handleUserAction(btn.dataset.userPk, btn.dataset.action); });
      });

      document.querySelectorAll(".js-del-student").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Delete student \"" + btn.dataset.label + "\"? The account will be soft-deleted (login blocked) while historical feedback remains preserved.", async function () {
            await window.SFMSApi.students.remove(btn.dataset.id);
            showToast("Student removed (historical feedback preserved).", "success");
            await loadAll();
          });
        });
      });
    }

    function bindTeacherRowButtons() {
      document.querySelectorAll(".js-edit-teacher").forEach(function (btn) {
        btn.addEventListener("click", function () {
          const t = state.teachers.find(function (x) { return x.id === Number(btn.dataset.id); });
          if (!t) return;
          document.getElementById("teacherEditId").value = t.id;
          document.getElementById("teacherUserId").value = t.userId;
          document.getElementById("teacherUserId").disabled = true;
          document.getElementById("teacherFullName").value = t.fullName;
          document.getElementById("teacherEmail").value = t.email;
          document.getElementById("teacherPhoneNumber").value = t.phoneNumber || "";
          document.getElementById("teacherPassword").value = "";
          document.getElementById("teacherDepartment").value = t.departmentId;
          document.getElementById("teacherDesignation").value = t.designation;
          document.getElementById("teacherSpecialization").value = t.specialization || "";
          document.getElementById("teacherFormTitle").textContent = "Edit Teacher (" + t.userId + ")";
          document.getElementById("cancelTeacherEditBtn").classList.remove("d-none");
        });
      });

      document.querySelectorAll("#teachersTableBody .js-view-user-details").forEach(function (btn) {
        btn.addEventListener("click", function () { openUserDetailsModal(btn.dataset.userPk); });
      });
      document.querySelectorAll("#teachersTableBody .js-row-status-action").forEach(function (btn) {
        btn.addEventListener("click", function () { handleUserAction(btn.dataset.userPk, btn.dataset.action); });
      });

      document.querySelectorAll(".js-del-teacher").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Delete teacher \"" + btn.dataset.label + "\"? Upcoming assignments will be cleared while historical feedback remains preserved.", async function () {
            await window.SFMSApi.teachers.remove(btn.dataset.id);
            showToast("Teacher removed (historical feedback preserved).", "success");
            await loadAll();
          });
        });
      });
    }

    function bindDepartmentRowButtons() {
      document.querySelectorAll(".js-edit-dept").forEach(function (btn) {
        btn.addEventListener("click", function () {
          document.getElementById("departmentEditId").value = btn.dataset.id;
          document.getElementById("departmentCode").value = btn.dataset.code;
          document.getElementById("departmentName").value = btn.dataset.name;
          document.getElementById("departmentFormTitle").textContent = "Edit Department (" + btn.dataset.code + ")";
          document.getElementById("cancelDepartmentEditBtn").classList.remove("d-none");
        });
      });

      document.querySelectorAll(".js-del-dept").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Delete department \"" + btn.dataset.label + "\"?", async function () {
            await window.SFMSApi.departments.remove(btn.dataset.id);
            showToast("Department deleted.", "success");
            await loadAll();
          });
        });
      });
    }

    function bindSubjectRowButtons() {
      document.querySelectorAll(".js-edit-subject").forEach(function (btn) {
        btn.addEventListener("click", function () {
          const sub = state.subjects.find(function (x) { return x.id === Number(btn.dataset.id); });
          if (!sub) return;
          document.getElementById("subjectEditId").value = sub.id;
          document.getElementById("subjectCode").value = sub.code;
          document.getElementById("subjectName").value = sub.name;
          document.getElementById("subjectDepartment").value = sub.departmentId;
          document.getElementById("subjectSemester").value = sub.semester;
          document.getElementById("subjectCredits").value = sub.credits;
          document.getElementById("subjectFormTitle").textContent = "Edit Subject (" + sub.code + ")";
          document.getElementById("cancelSubjectEditBtn").classList.remove("d-none");
        });
      });

      document.querySelectorAll(".js-del-subject").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Delete subject \"" + btn.dataset.label + "\"?", async function () {
            await window.SFMSApi.subjects.remove(btn.dataset.id);
            showToast("Subject deleted.", "success");
            await loadAll();
          });
        });
      });
    }

    function bindAssignmentRowButtons() {
      document.querySelectorAll(".js-del-assign").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Remove assignment \"" + btn.dataset.label + "\"?", async function () {
            await window.SFMSApi.assignments.remove(btn.dataset.id);
            showToast("Assignment removed.", "success");
            await loadAll();
          });
        });
      });
    }

    function bindFeedbackRowButtons() {
      document.querySelectorAll(".js-del-feedback").forEach(function (btn) {
        btn.addEventListener("click", function () {
          confirmDelete("Delete feedback #" + btn.dataset.id + "?", async function () {
            await window.SFMSApi.feedback.remove(btn.dataset.id);
            showToast("Feedback deleted.", "success");
            await loadAll();
          });
        });
      });
    }

    function resetTeacherForm() {
      document.getElementById("teacherForm").reset();
      document.getElementById("teacherEditId").value = "";
      document.getElementById("teacherUserId").disabled = false;
      document.getElementById("teacherFormTitle").textContent = "Add New Teacher";
      document.getElementById("cancelTeacherEditBtn").classList.add("d-none");
    }

    function resetStudentForm() {
      document.getElementById("studentForm").reset();
      document.getElementById("studentEditId").value = "";
      document.getElementById("studentUserId").disabled = false;
      document.getElementById("studentFormTitle").textContent = "Add New Student";
      document.getElementById("cancelStudentEditBtn").classList.add("d-none");
    }

    function resetDepartmentForm() {
      document.getElementById("departmentForm").reset();
      document.getElementById("departmentEditId").value = "";
      document.getElementById("departmentFormTitle").textContent = "Add New Department";
      document.getElementById("cancelDepartmentEditBtn").classList.add("d-none");
    }

    function resetSubjectForm() {
      document.getElementById("subjectForm").reset();
      document.getElementById("subjectEditId").value = "";
      document.getElementById("subjectFormTitle").textContent = "Add New Subject";
      document.getElementById("cancelSubjectEditBtn").classList.add("d-none");
    }

    document.getElementById("cancelTeacherEditBtn").addEventListener("click", resetTeacherForm);
    document.getElementById("cancelStudentEditBtn").addEventListener("click", resetStudentForm);
    document.getElementById("cancelDepartmentEditBtn").addEventListener("click", resetDepartmentForm);
    document.getElementById("cancelSubjectEditBtn").addEventListener("click", resetSubjectForm);

    document.getElementById("teacherForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      const editId = document.getElementById("teacherEditId").value;
      const body = {
        userId: document.getElementById("teacherUserId").value.trim(),
        fullName: document.getElementById("teacherFullName").value.trim(),
        email: document.getElementById("teacherEmail").value.trim(),
        phoneNumber: document.getElementById("teacherPhoneNumber").value.trim(),
        password: document.getElementById("teacherPassword").value,
        departmentId: Number(document.getElementById("teacherDepartment").value),
        designation: document.getElementById("teacherDesignation").value.trim(),
        specialization: document.getElementById("teacherSpecialization").value.trim(),
      };
      try {
        if (editId) {
          await window.SFMSApi.teachers.update(editId, body);
          showToast("Teacher updated!", "success");
        } else {
          await window.SFMSApi.teachers.create(body);
          showToast("Teacher added!", "success");
        }
        resetTeacherForm();
        await loadAll();
      } catch (err) {
        showToast(err.message, "danger");
      }
    });

    document.getElementById("studentForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      const editId = document.getElementById("studentEditId").value;
      const body = {
        userId: document.getElementById("studentUserId").value.trim(),
        fullName: document.getElementById("studentFullName").value.trim(),
        email: document.getElementById("studentEmail").value.trim(),
        phoneNumber: document.getElementById("studentPhoneNumber").value.trim(),
        password: document.getElementById("studentPassword").value,
        departmentId: Number(document.getElementById("studentDepartment").value),
        semester: Number(document.getElementById("studentSemester").value),
        rollNumber: document.getElementById("studentRollNumber").value.trim(),
      };
      try {
        if (editId) {
          await window.SFMSApi.students.update(editId, body);
          showToast("Student updated!", "success");
        } else {
          await window.SFMSApi.students.create(body);
          showToast("Student added!", "success");
        }
        resetStudentForm();
        await loadAll();
      } catch (err) {
        showToast(err.message, "danger");
      }
    });

    document.getElementById("departmentForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      const editId = document.getElementById("departmentEditId").value;
      const body = {
        code: document.getElementById("departmentCode").value.trim(),
        name: document.getElementById("departmentName").value.trim(),
      };
      try {
        if (editId) {
          await window.SFMSApi.departments.update(editId, body);
          showToast("Department updated!", "success");
        } else {
          await window.SFMSApi.departments.create(body);
          showToast("Department added!", "success");
        }
        resetDepartmentForm();
        await loadAll();
      } catch (err) {
        showToast(err.message, "danger");
      }
    });

    document.getElementById("subjectForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      const editId = document.getElementById("subjectEditId").value;
      const body = {
        code: document.getElementById("subjectCode").value.trim(),
        name: document.getElementById("subjectName").value.trim(),
        departmentId: Number(document.getElementById("subjectDepartment").value),
        semester: Number(document.getElementById("subjectSemester").value),
        credits: Number(document.getElementById("subjectCredits").value),
      };
      try {
        if (editId) {
          await window.SFMSApi.subjects.update(editId, body);
          showToast("Subject updated!", "success");
        } else {
          await window.SFMSApi.subjects.create(body);
          showToast("Subject added!", "success");
        }
        resetSubjectForm();
        await loadAll();
      } catch (err) {
        showToast(err.message, "danger");
      }
    });

    document.getElementById("assignmentForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      try {
        await window.SFMSApi.assignments.create({
          teacherId: Number(document.getElementById("assignTeacherSelect").value),
          subjectId: Number(document.getElementById("assignSubjectSelect").value),
          evaluationCycle: document.getElementById("assignCycleInput").value.trim(),
        });
        showToast("Teacher assigned to subject!", "success");
        await loadAll();
      } catch (err) {
        showToast(err.message, "danger");
      }
    });

    document.getElementById("changePasswordForm").addEventListener("submit", async function (e) {
      e.preventDefault();
      const alertEl = document.getElementById("changePasswordAlert");
      const cur = document.getElementById("currentPasswordInput").value;
      const next = document.getElementById("newPasswordInput").value;
      const confirm = document.getElementById("confirmNewPasswordInput").value;

      function showPwAlert(msg, type) {
        alertEl.className = "alert alert-" + type + " border-0 rounded-3 small mb-3";
        alertEl.textContent = msg;
      }

      if (next.length < 6) {
        showPwAlert("New password must be at least 6 characters.", "warning");
        return;
      }
      if (next !== confirm) {
        showPwAlert("New password and confirmation do not match.", "warning");
        return;
      }
      try {
        const res = await window.SFMSApi.admin.changePassword({ currentPassword: cur, newPassword: next });
        document.getElementById("changePasswordForm").reset();
        showPwAlert(res.message || "Password updated successfully.", "success");
        showToast("Password changed successfully.", "success");
      } catch (err) {
        showPwAlert(err.message || "Failed to update password.", "danger");
      }
    });

    const userDetailsModalEl = document.getElementById("userDetailsModal");
    const userDetailsModal = userDetailsModalEl && window.bootstrap ? new window.bootstrap.Modal(userDetailsModalEl) : null;

    function formatStatusBadge(status) {
      switch ((status || "").toUpperCase()) {
        case "PENDING":
          return '<span class="badge rounded-pill" style="background-color:#fef3c7;color:#b45309;">PENDING</span>';
        case "APPROVED":
          return '<span class="badge rounded-pill" style="background-color:#dcfce7;color:#15803d;">APPROVED</span>';
        case "REJECTED":
          return '<span class="badge rounded-pill" style="background-color:#fee2e2;color:#b91c1c;">REJECTED</span>';
        case "DEACTIVATED":
          return '<span class="badge rounded-pill" style="background-color:#e2e8f0;color:#475569;">DEACTIVATED</span>';
        default:
          return '<span class="badge rounded-pill bg-light text-dark">' + escapeHtml(status || "UNKNOWN") + "</span>";
      }
    }

    async function handleUserAction(userPk, action) {
      try {
        if (action === "approve") {
          await window.SFMSApi.admin.approveUser(userPk);
          showToast("User account approved and activated.", "success");
        } else if (action === "reject") {
          await window.SFMSApi.admin.rejectUser(userPk);
          showToast("User registration rejected.", "warning");
        } else if (action === "activate") {
          await window.SFMSApi.admin.activateUser(userPk);
          showToast("User account activated.", "success");
        } else if (action === "deactivate") {
          await window.SFMSApi.admin.deactivateUser(userPk);
          showToast("User account deactivated.", "warning");
        }
        if (userDetailsModal) userDetailsModal.hide();
        await loadAll();
      } catch (err) {
        showToast(err.message || "Failed to update account status.", "danger");
      }
    }

    function openUserDetailsModal(userPk) {
      const users = (state.usersManagement && state.usersManagement.users) || [];
      const u = users.find(function (x) { return Number(x.id) === Number(userPk); });
      if (!u) return;

      document.getElementById("userDetailsModalLabel").textContent = u.fullName + " (" + u.userId + ")";
      document.getElementById("userDetailsSubtitle").textContent = u.role + " Account · Registered " + (u.registeredAt || "").replace("T", " ").slice(0, 19);

      const items = [
        { label: "Full Name", value: u.fullName },
        { label: "User ID", value: u.userId },
        { label: "Role", value: u.role },
        { label: "Account Status", html: formatStatusBadge(u.status) },
        { label: "Email Address", value: u.email },
        { label: "Phone Number", value: u.phoneNumber || "N/A" },
        { label: "Department", value: u.departmentName },
        {
          label: u.role === "STUDENT" ? "Semester & Roll / USN" : "Designation",
          value: u.role === "STUDENT"
            ? "Semester " + (u.semester || "-") + " · " + (u.rollNumber || u.userId)
            : (u.designation || "Faculty"),
        },
        { label: "Registered At (UTC)", value: (u.registeredAt || "").replace("T", " ").slice(0, 19) },
      ];

      document.getElementById("userDetailsBodyGrid").innerHTML = items
        .map(function (it) {
          return (
            '<div class="col-12 col-sm-6">' +
            '<div class="soft-gray-card h-100 p-3">' +
            '<div class="small text-muted">' + escapeHtml(it.label) + "</div>" +
            '<div class="fw-semibold text-dark mt-1">' + (it.html ? it.html : escapeHtml(String(it.value || "-"))) + "</div>" +
            "</div></div>"
          );
        })
        .join("");

      const actionGroup = document.getElementById("userDetailsActionGroup");
      let btns = "";
      if (u.status === "PENDING") {
        btns += '<button type="button" class="btn btn-success btn-sm js-modal-user-action" data-action="approve"><i class="bi bi-check-circle me-1"></i>Approve</button>';
        btns += '<button type="button" class="btn btn-outline-danger btn-sm js-modal-user-action" data-action="reject"><i class="bi bi-x-circle me-1"></i>Reject</button>';
      } else if (u.status === "APPROVED") {
        btns += '<button type="button" class="btn btn-outline-warning btn-sm js-modal-user-action" data-action="deactivate"><i class="bi bi-pause-circle me-1"></i>Deactivate</button>';
      } else {
        btns += '<button type="button" class="btn btn-success btn-sm js-modal-user-action" data-action="activate"><i class="bi bi-play-circle me-1"></i>Activate</button>';
      }
      actionGroup.innerHTML = btns;
      actionGroup.querySelectorAll(".js-modal-user-action").forEach(function (b) {
        b.addEventListener("click", function () {
          handleUserAction(u.id, b.dataset.action);
        });
      });

      if (userDetailsModal) userDetailsModal.show();
    }

    function renderUsersManagement() {
      const mgmt = state.usersManagement || {};
      const summary = mgmt.summary || {};
      const users = mgmt.users || [];

      document.getElementById("umStudentCount").textContent = String(summary.studentCount || 0);
      document.getElementById("umTeacherCount").textContent = String(summary.teacherCount || 0);
      document.getElementById("umPendingCount").textContent = String(summary.pendingCount || 0);
      document.getElementById("umApprovedCount").textContent = String(summary.approvedCount || 0);

      const pendingBadge = document.getElementById("sidebarPendingBadge");
      if (pendingBadge) {
        const pc = Number(summary.pendingCount || 0);
        pendingBadge.textContent = String(pc);
        pendingBadge.classList.toggle("d-none", pc === 0);
      }

      const search = (document.getElementById("userMgmtSearch").value || "").trim().toLowerCase();
      const roleFilter = document.getElementById("userMgmtRoleFilter").value;
      const statusFilter = document.getElementById("userMgmtStatusFilter").value;

      const filtered = users.filter(function (u) {
        const matchesSearch =
          !search ||
          (u.fullName || "").toLowerCase().includes(search) ||
          (u.userId || "").toLowerCase().includes(search) ||
          (u.email || "").toLowerCase().includes(search) ||
          (u.departmentName || "").toLowerCase().includes(search);
        const matchesRole = roleFilter === "ALL" || u.role === roleFilter;
        const matchesStatus = statusFilter === "ALL" || u.status === statusFilter;
        return matchesSearch && matchesRole && matchesStatus;
      });

      const tbody = document.getElementById("userManagementTableBody");
      if (!filtered.length) {
        tbody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No matching user accounts found.</td></tr>';
        return;
      }

      tbody.innerHTML = filtered
        .map(function (u) {
          const roleBadge =
            u.role === "TEACHER"
              ? '<span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;">TEACHER</span>'
              : '<span class="badge rounded-pill" style="background-color:#ccfbf1;color:#0f766e;">STUDENT</span>';

          let actionBtns =
            '<button type="button" class="btn btn-sm btn-soft-back me-1 js-user-details" data-id="' + u.id + '" title="View Registration Details"><i class="bi bi-eye"></i></button>';

          if (u.status === "PENDING") {
            actionBtns +=
              '<button type="button" class="btn btn-sm btn-outline-success me-1 js-user-action" data-id="' + u.id + '" data-action="approve">Approve</button>' +
              '<button type="button" class="btn btn-sm btn-outline-danger js-user-action" data-id="' + u.id + '" data-action="reject">Reject</button>';
          } else if (u.status === "APPROVED") {
            actionBtns +=
              '<button type="button" class="btn btn-sm btn-outline-warning js-user-action" data-id="' + u.id + '" data-action="deactivate">Deactivate</button>';
          } else {
            actionBtns +=
              '<button type="button" class="btn btn-sm btn-outline-success js-user-action" data-id="' + u.id + '" data-action="activate">Activate</button>';
          }

          return (
            "<tr>" +
            '<td><div class="fw-semibold text-dark">' + escapeHtml(u.fullName) + '</div><div class="small text-muted">' + escapeHtml(u.phoneNumber || "") + "</div></td>" +
            '<td><div class="fw-bold text-dark">' + escapeHtml(u.userId) + "</div>" + roleBadge + "</td>" +
            '<td class="small">' + escapeHtml(u.email) + "</td>" +
            '<td class="small">' + escapeHtml(u.departmentName) + "</td>" +
            '<td class="small text-muted">' + escapeHtml((u.registeredAt || "").slice(0, 10)) + "</td>" +
            "<td>" + formatStatusBadge(u.status) + "</td>" +
            '<td class="text-end text-nowrap">' + actionBtns + "</td>" +
            "</tr>"
          );
        })
        .join("");

      tbody.querySelectorAll(".js-user-details").forEach(function (btn) {
        btn.addEventListener("click", function () { openUserDetailsModal(btn.dataset.id); });
      });
      tbody.querySelectorAll(".js-user-action").forEach(function (btn) {
        btn.addEventListener("click", function () { handleUserAction(btn.dataset.id, btn.dataset.action); });
      });
    }

    ["userMgmtSearch", "userMgmtRoleFilter", "userMgmtStatusFilter"].forEach(function (id) {
      const el = document.getElementById(id);
      if (el) {
        el.addEventListener(id === "userMgmtSearch" ? "input" : "change", renderUsersManagement);
      }
    });
    const resetUserMgmtBtn = document.getElementById("userMgmtResetBtn");
    if (resetUserMgmtBtn) {
      resetUserMgmtBtn.addEventListener("click", function () {
        document.getElementById("userMgmtSearch").value = "";
        document.getElementById("userMgmtRoleFilter").value = "ALL";
        document.getElementById("userMgmtStatusFilter").value = "ALL";
        renderUsersManagement();
      });
    }

    async function loadAll() {
      const loadingBar = document.getElementById("adminLoadingBar");
      const alertBox = document.getElementById("adminAlert");
      if (loadingBar) loadingBar.classList.remove("d-none");
      alertBox.className = "d-none";

      try {
        const data = await window.SFMSApi.admin.getDashboard();
        state = {
          departments: data.departments || [],
          teachers: data.teachers || [],
          students: data.students || [],
          subjects: data.subjects || [],
          assignments: data.assignments || [],
          feedbacks: data.feedbacks || [],
          usersManagement: data.usersManagement || { summary: {}, users: [] },
          departmentReports: data.departmentReports || [],
          teacherAnalytics: data.teacherAnalytics || [],
          subjectAnalytics: data.subjectAnalytics || [],
          monthlyAnalytics: data.monthlyAnalytics || [],
          ratingDistribution: data.ratingDistribution || {},
          overallAverageRating: data.overallAverageRating || 0,
          satisfactionPercentage: data.satisfactionPercentage || 0,
          studentParticipationPercentage: data.studentParticipationPercentage || 0,
          participatingStudents: data.participatingStudents || 0,
        };

        document.getElementById("statTotalStudents").textContent = String(data.totalStudents || 0);
        document.getElementById("statTotalTeachers").textContent = String(data.totalTeachers || 0);
        document.getElementById("statTotalSubjects").textContent = String(data.totalSubjects || 0);
        document.getElementById("statTotalFeedback").textContent = String(data.totalFeedback || 0);

        populateDepartmentSelects();
        renderProfileAndSystemInfo();
        renderOverviewSummary();
        renderUsersManagement();
        renderStudentsTable();
        renderTeachersTable();
        renderDepartmentsTable();
        renderSubjectsTable();
        renderAssignmentsTable();
        renderFeedbackTable();
        renderReports();
        renderCharts();
      } catch (err) {
        alertBox.className = "alert alert-danger border-0 rounded-3 small mb-3 d-flex align-items-center justify-content-between";
        alertBox.innerHTML =
          '<span><i class="bi bi-exclamation-triangle me-2"></i>' +
          escapeHtml(err.message || "Failed to load admin dashboard.") +
          '</span><button type="button" id="retryAdminBtn" class="btn btn-sm btn-soft-back">Retry</button>';
        const retryBtn = document.getElementById("retryAdminBtn");
        if (retryBtn) retryBtn.addEventListener("click", loadAll);
      } finally {
        if (loadingBar) loadingBar.classList.add("d-none");
      }
    }

    await loadAll();
  });
})(window, document);
