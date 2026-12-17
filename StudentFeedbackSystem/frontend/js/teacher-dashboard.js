/**
 * Teacher Dashboard Controller (Phase 3 - Read-only analytics, charts, anonymous reviews, reports)
 */
(function (window, document) {
  document.addEventListener("DOMContentLoaded", async function () {
    const session = window.SFMS.requireRole("TEACHER");
    if (!session) return;

    const { escapeHtml, showToast, renderStars, setupSectionNav } = window.SFMSUI;
    const nav = setupSectionNav(".sidebar-nav-link", ".dashboard-section", "active--teacher");

    ["logoutBtnSidebar", "logoutBtnMobile", "logoutBtnTop"].forEach(function (id) {
      const btn = document.getElementById(id);
      if (btn) {
        btn.addEventListener("click", function () {
          window.SFMS.logout();
        });
      }
    });

    const quickReportsBtn = document.getElementById("quickReportsBtn");
    if (quickReportsBtn) {
      quickReportsBtn.addEventListener("click", function () {
        nav.activate("reportsSection");
      });
    }

    const viewAllReviewsBtn = document.getElementById("viewAllReviewsBtn");
    if (viewAllReviewsBtn) {
      viewAllReviewsBtn.addEventListener("click", function () {
        nav.activate("commentsSection");
      });
    }

    const topProfileBtn = document.getElementById("topProfileBtn");
    if (topProfileBtn) {
      topProfileBtn.addEventListener("click", function () {
        nav.activate("profileSection");
      });
    }

    let charts = {};
    let dashboardData = null;
    let allComments = [];

    function destroyChart(key) {
      if (charts[key]) {
        charts[key].destroy();
        charts[key] = null;
      }
    }

    function getInitials(name) {
      const parts = String(name || "Teacher").trim().split(/\s+/).filter(Boolean);
      if (!parts.length) return "TR";
      if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }

    function renderProfile(profile, subjects) {
      const fullName = profile.fullName || session.user.fullName || "Faculty";
      const userId = profile.userId || session.user.userId || "";
      const initials = getInitials(fullName);

      document.getElementById("welcomeHeading").textContent = "Welcome, " + fullName;
      document.getElementById("bannerGreeting").textContent = "Faculty Analytics — " + fullName;
      document.getElementById("teacherMetaLine").textContent =
        userId + " · " + (profile.departmentName || "Department") + " · " + (profile.designation || "Faculty");

      document.getElementById("teacherAvatarInitials").textContent = initials;
      document.getElementById("profileAvatarCircle").textContent = initials;
      document.getElementById("topTeacherName").textContent = fullName;
      document.getElementById("profileFullName").textContent = fullName;
      document.getElementById("profileUserId").textContent = "Teacher ID: " + userId;

      const fields = [
        { label: "Teacher Name", value: fullName },
        { label: "Teacher ID", value: userId },
        { label: "Department", value: profile.departmentName || "-" },
        { label: "Designation", value: profile.designation || "-" },
        { label: "Email Address", value: profile.email || session.user.email || "-" },
        { label: "Specialization", value: profile.specialization || "-" },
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

      const assignedWrap = document.getElementById("profileAssignedSubjects");
      if (!subjects || !subjects.length) {
        assignedWrap.innerHTML = '<span class="small text-muted">No subjects assigned yet.</span>';
      } else {
        assignedWrap.innerHTML = subjects
          .map(function (s) {
            return (
              '<span class="badge rounded-pill px-3 py-2 fw-semibold" style="background-color:#e0f2fe;color:#0369a1;">' +
              escapeHtml(s.subjectCode) + " — " + escapeHtml(s.subjectName) +
              " (Sem " + escapeHtml(s.semester || "-") + ")" +
              "</span>"
            );
          })
          .join("");
      }
    }

    function renderNotifications(comments) {
      const badge = document.getElementById("notificationCountBadge");
      const summaryPill = document.getElementById("notificationSummaryPill");
      const listEl = document.getElementById("notificationList");

      summaryPill.textContent = comments.length + " total";
      if (comments.length > 0) {
        badge.textContent = String(Math.min(comments.length, 99));
        badge.classList.remove("d-none");
        listEl.innerHTML = comments
          .slice(0, 3)
          .map(function (c) {
            return (
              '<button type="button" class="btn btn-light w-100 text-start border rounded-3 mb-2 p-2 js-notif-review">' +
              '<div class="d-flex justify-content-between align-items-center">' +
              '<span class="fw-semibold text-dark small">' + escapeHtml(c.subjectCode) + " · " + escapeHtml(c.subjectName) + "</span>" +
              '<span class="badge rounded-pill" style="background-color:#ccfbf1;color:#0f766e;">' + c.overallRating + "/5</span>" +
              "</div>" +
              '<div class="text-muted text-truncate mt-1" style="font-size:0.75rem;">Anonymous · ' + escapeHtml((c.createdAt || "").slice(0, 10)) + "</div>" +
              "</button>"
            );
          })
          .join("");
        listEl.querySelectorAll(".js-notif-review").forEach(function (btn) {
          btn.addEventListener("click", function () {
            nav.activate("commentsSection");
          });
        });
      } else {
        badge.classList.add("d-none");
        listEl.innerHTML = '<div class="text-muted small py-2">No student reviews received yet.</div>';
      }
    }

    function renderAnalysisDimensionCards(data) {
      const c = data.criteriaAverages || {};
      const dims = [
        { label: "Teaching Quality", val: c.teachingQuality || 0, bg: "#eef5ff", color: "#1d4ed8" },
        { label: "Communication Skills", val: c.communication || 0, bg: "#e0f2fe", color: "#0369a1" },
        { label: "Subject Knowledge", val: c.subjectKnowledge || 0, bg: "#cffafe", color: "#0e7490" },
        { label: "Classroom Interaction", val: c.interaction || 0, bg: "#ccfbf1", color: "#0f766e" },
        { label: "Overall Rating", val: data.overallRating || 0, bg: "#f4f1ff", color: "#5b21b6" },
      ];

      document.getElementById("criteriaDimensionCards").innerHTML = dims
        .map(function (d) {
          const pct = Math.min(100, Math.round((Number(d.val) / 5) * 100));
          return (
            '<div class="col-12 col-sm-6 col-xl">' +
            '<div class="soft-gray-card h-100">' +
            '<div class="small text-muted fw-semibold">' + escapeHtml(d.label) + "</div>" +
            '<div class="h4 fw-bold mt-1 mb-2" style="color:' + d.color + ';">' + Number(d.val).toFixed(2) + ' <span class="fs-6 text-muted fw-normal">/ 5</span></div>' +
            '<div class="progress" style="height:6px;background-color:#e2e8f0;">' +
            '<div class="progress-bar rounded-pill" style="width:' + pct + "%;background-color:" + d.color + ';"></div>' +
            "</div></div></div>"
          );
        })
        .join("");
    }

    function renderPerformanceSummary(data) {
      const subjects = data.subjectBreakdown || [];
      const topSubject = subjects
        .slice()
        .sort(function (a, b) { return (b.overallAvg || 0) - (a.overallAvg || 0); })[0];

      const summaryItems = [
        { label: "Overall Average", value: Number(data.overallRating || 0).toFixed(2) + " / 5", sub: "Across all subjects" },
        { label: "Satisfaction Score", value: Math.round(data.satisfactionPercentage || 0) + "%", sub: "Ratings >= 4 stars" },
        { label: "Total Reviews", value: String(data.totalFeedback || 0), sub: "Anonymous submissions" },
        { label: "Top Rated Subject", value: topSubject ? topSubject.subjectCode : "-", sub: topSubject ? Number(topSubject.overallAvg || 0).toFixed(2) + " / 5 avg" : "No data" },
      ];

      document.getElementById("performanceSummaryCards").innerHTML = summaryItems
        .map(function (s) {
          return (
            '<div class="col-12 col-sm-6 col-xl-3">' +
            '<div class="soft-gray-card h-100">' +
            '<div class="small text-muted fw-semibold">' + escapeHtml(s.label) + "</div>" +
            '<div class="h4 fw-bold text-dark mt-1 mb-0">' + escapeHtml(s.value) + "</div>" +
            '<div class="small text-muted mt-1">' + escapeHtml(s.sub) + "</div>" +
            "</div></div>"
          );
        })
        .join("");
    }

    function renderCharts(data) {
      if (!window.Chart) return;

      const c = data.criteriaAverages || {};
      const criteriaLabels = ["Teaching Quality", "Communication Skills", "Subject Knowledge", "Classroom Interaction", "Overall Rating"];
      const criteriaValues = [
        c.teachingQuality || 0,
        c.communication || 0,
        c.subjectKnowledge || 0,
        c.interaction || 0,
        data.overallRating || 0,
      ];
      const pastelBars = ["#93c5fd", "#7dd3fc", "#67e8f9", "#5eead4", "#a5b4fc"];

      destroyChart("overviewBar");
      charts.overviewBar = new window.Chart(document.getElementById("overviewBarChart"), {
        type: "bar",
        data: {
          labels: criteriaLabels,
          datasets: [{ label: "Average Score (1–5)", data: criteriaValues, backgroundColor: pastelBars, borderRadius: 10, borderSkipped: false }],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } }, x: { grid: { display: false } } },
          plugins: { legend: { display: false } },
        },
      });

      destroyChart("criteriaBar");
      charts.criteriaBar = new window.Chart(document.getElementById("criteriaBarChart"), {
        type: "bar",
        data: {
          labels: criteriaLabels,
          datasets: [{ label: "Average Rating", data: criteriaValues, backgroundColor: pastelBars, borderRadius: 10, borderSkipped: false }],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } }, x: { grid: { display: false } } },
          plugins: { legend: { display: false } },
        },
      });

      destroyChart("criteriaRadar");
      charts.criteriaRadar = new window.Chart(document.getElementById("criteriaRadarChart"), {
        type: "radar",
        data: {
          labels: ["Teaching", "Communication", "Knowledge", "Interaction", "Overall"],
          datasets: [
            {
              label: "Faculty Score",
              data: criteriaValues,
              backgroundColor: "rgba(125, 211, 252, 0.35)",
              borderColor: "#0284c7",
              pointBackgroundColor: "#0d9488",
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: { r: { min: 0, max: 5, ticks: { stepSize: 1 } } },
        },
      });

      destroyChart("subjectComparison");
      const subjects = data.subjectBreakdown || [];
      charts.subjectComparison = new window.Chart(document.getElementById("subjectComparisonChart"), {
        type: "bar",
        data: {
          labels: subjects.map(function (s) { return s.subjectCode; }),
          datasets: [
            {
              label: "Overall Subject Rating",
              data: subjects.map(function (s) { return s.overallAvg || 0; }),
              backgroundColor: ["#7dd3fc", "#5eead4", "#93c5fd", "#a5f3fc"],
              borderRadius: 10,
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } } },
          plugins: { legend: { display: false } },
        },
      });

      destroyChart("dist");
      const dist = data.ratingDistribution || { "5": 0, "4": 0, "3": 0, "2": 0, "1": 0 };
      charts.dist = new window.Chart(document.getElementById("ratingDistChart"), {
        type: "doughnut",
        data: {
          labels: ["5 Stars", "4 Stars", "3 Stars", "2 Stars", "1 Star"],
          datasets: [
            {
              data: [dist["5"] || 0, dist["4"] || 0, dist["3"] || 0, dist["2"] || 0, dist["1"] || 0],
              backgroundColor: ["#5eead4", "#7dd3fc", "#93c5fd", "#ddd6fe", "#fecdd3"],
              borderWidth: 2,
              borderColor: "#ffffff",
            },
          ],
        },
        options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: "bottom" } } },
      });

      destroyChart("monthly");
      const monthly = data.monthlyReports || [];
      charts.monthly = new window.Chart(document.getElementById("monthlyTrendChart"), {
        type: "line",
        data: {
          labels: monthly.map(function (m) { return m.month; }),
          datasets: [
            {
              label: "Average Rating",
              data: monthly.map(function (m) { return m.averageRating; }),
              borderColor: "#0284c7",
              backgroundColor: "rgba(125, 211, 252, 0.35)",
              fill: true,
              tension: 0.35,
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, max: 5, grid: { color: "#f1f5f9" } } },
        },
      });
    }

    function renderComments() {
      const list = document.getElementById("anonymousCommentsList");
      const filterSubject = document.getElementById("commentSubjectFilter").value || "ALL";
      const filterCycle = document.getElementById("commentCycleFilter").value || "ALL";
      const filtered = allComments.filter(function (c) {
        const matchSub = filterSubject === "ALL" || String(c.subjectCode) === filterSubject;
        const matchCycle = filterCycle === "ALL" || String(c.evaluationCycle || "") === filterCycle;
        return matchSub && matchCycle;
      });

      if (!filtered.length) {
        list.innerHTML = '<div class="col-12 text-center text-muted py-4">No anonymous student reviews found for this filter.</div>';
        return;
      }

      list.innerHTML = filtered
        .map(function (c) {
          return (
            '<div class="col-12 col-md-6">' +
            '<div class="soft-gray-card h-100" style="background-color:#f8fcff;border-color:#dbeafe;">' +
            '<div class="d-flex justify-content-between align-items-center mb-2">' +
            '<span class="badge rounded-pill" style="background-color:#e0f2fe;color:#0369a1;">' + escapeHtml(c.subjectCode) + " · " + escapeHtml(c.subjectName) + "</span>" +
            '<span class="small fw-semibold">' + renderStars(c.overallRating) + " (" + c.overallRating + "/5)</span>" +
            "</div>" +
            '<p class="text-dark mb-2 small">"' + escapeHtml(c.comments) + '"</p>' +
            '<div class="d-flex justify-content-between small text-muted">' +
            '<span><i class="bi bi-incognito me-1"></i>Anonymous Student · ' + escapeHtml(c.evaluationCycle || "FALL-2026") + "</span>" +
            "<span>" + escapeHtml((c.createdAt || "").slice(0, 10)) + "</span>" +
            "</div></div></div>"
          );
        })
        .join("");
    }

    function renderOverviewRecentReviews(comments) {
      const wrap = document.getElementById("overviewRecentReviews");
      if (!comments.length) {
        wrap.innerHTML = '<div class="text-muted small py-3">No reviews received yet.</div>';
        return;
      }
      wrap.innerHTML = comments
        .slice(0, 3)
        .map(function (c) {
          return (
            '<div class="soft-gray-card p-3">' +
            '<div class="d-flex justify-content-between align-items-center mb-1">' +
            '<span class="small fw-bold text-primary">' + escapeHtml(c.subjectCode) + " · " + escapeHtml(c.subjectName) + "</span>" +
            '<span class="small">' + renderStars(c.overallRating) + "</span>" +
            "</div>" +
            '<div class="small text-secondary mb-1">"' + escapeHtml(c.comments) + '"</div>' +
            '<div class="text-muted" style="font-size:0.75rem;">Anonymous · ' + escapeHtml((c.createdAt || "").slice(0, 10)) + "</div>" +
            "</div>"
          );
        })
        .join("");
    }

    function csvCell(val) {
      const s = String(val === null || val === undefined ? "" : val).replace(/"/g, '""');
      return '"' + s + '"';
    }

    function downloadCsvReport() {
      if (!dashboardData) return;
      const p = dashboardData.profile || {};
      const lines = [
        ["Teacher Performance Report", p.fullName || "", p.userId || ""].map(csvCell).join(","),
        ["Department", p.departmentName || "", "Overall Rating", dashboardData.overallRating || 0, "Satisfaction %", Math.round(dashboardData.satisfactionPercentage || 0)].map(csvCell).join(","),
        "",
        ["Subject Code", "Subject Name", "Semester", "Department", "Total Feedback", "Average Rating"].map(csvCell).join(","),
      ];
      (dashboardData.subjectBreakdown || []).forEach(function (s) {
        lines.push([s.subjectCode, s.subjectName, s.semester || "-", s.departmentName || "-", s.feedbackCount, s.overallAvg].map(csvCell).join(","));
      });
      lines.push("");
      lines.push(["Month", "Feedback Count", "Average Rating", "Satisfaction %"].map(csvCell).join(","));
      (dashboardData.monthlyReports || []).forEach(function (m) {
        lines.push([m.month, m.count, m.averageRating, Math.round(m.satisfactionPercentage || 0)].map(csvCell).join(","));
      });

      const blob = new Blob([lines.join("\n")], { type: "text/csv;charset=utf-8;" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "teacher-performance-report-" + (p.userId || "faculty") + ".csv";
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast("Performance report downloaded as CSV.", "success");
    }

    document.getElementById("downloadReportBtn").addEventListener("click", downloadCsvReport);
    document.getElementById("printReportBtn").addEventListener("click", function () { window.print(); });

    async function loadDashboard() {
      const loadingBar = document.getElementById("teacherLoadingBar");
      const alertBox = document.getElementById("teacherAlert");
      if (loadingBar) loadingBar.classList.remove("d-none");
      alertBox.className = "d-none";

      try {
        const data = await window.SFMSApi.teacher.getDashboard();
        dashboardData = data;
        const subjects = data.subjectBreakdown || [];

        renderProfile(data.profile || {}, subjects);

        document.getElementById("statSubjectCount").textContent = String(subjects.length);
        document.getElementById("statTotalFeedback").textContent = String(data.totalFeedback || 0);
        document.getElementById("statOverallRating").textContent = Number(data.overallRating || 0).toFixed(2);
        document.getElementById("statSatisfactionPct").textContent = String(Math.round(data.satisfactionPercentage || 0)) + "%";
        document.getElementById("subjectsCountBadge").textContent = subjects.length + " Assigned";

        // My Subjects table
        const subjectBody = document.getElementById("subjectStatsBody");
        if (!subjects.length) {
          subjectBody.innerHTML = '<tr><td colspan="6" class="text-center text-muted py-4">No subjects assigned yet.</td></tr>';
        } else {
          subjectBody.innerHTML = subjects
            .map(function (s) {
              return (
                "<tr>" +
                '<td class="fw-semibold">' + escapeHtml(s.subjectCode) + "</td>" +
                '<td class="fw-medium text-dark">' + escapeHtml(s.subjectName) + "</td>" +
                "<td>Semester " + escapeHtml(s.semester || "-") + "</td>" +
                "<td>" + escapeHtml(s.departmentName || "-") + "</td>" +
                "<td>" + s.feedbackCount + "</td>" +
                '<td><span class="badge rounded-pill" style="background-color:#cffafe;color:#0e7490;">' + Number(s.overallAvg || 0).toFixed(2) + " / 5</span></td>" +
                "</tr>"
              );
            })
            .join("");
        }

        // Anonymous reviews filters & list (subject + evaluation cycle)
        allComments = data.anonymousComments || [];
        const filterSel = document.getElementById("commentSubjectFilter");
        const cycleSel = document.getElementById("commentCycleFilter");
        filterSel.innerHTML = '<option value="ALL">All Assigned Subjects</option>';
        cycleSel.innerHTML = '<option value="ALL">All Cycles</option>';

        const uniqueSubjects = new Map();
        const uniqueCycles = new Set();
        allComments.forEach(function (c) {
          uniqueSubjects.set(c.subjectCode, c.subjectName);
          if (c.evaluationCycle) uniqueCycles.add(c.evaluationCycle);
        });
        uniqueSubjects.forEach(function (name, code) {
          const opt = document.createElement("option");
          opt.value = code;
          opt.textContent = code + " - " + name;
          filterSel.appendChild(opt);
        });
        uniqueCycles.forEach(function (cyc) {
          const opt = document.createElement("option");
          opt.value = cyc;
          opt.textContent = cyc;
          cycleSel.appendChild(opt);
        });

        filterSel.onchange = renderComments;
        cycleSel.onchange = renderComments;
        renderComments();
        renderOverviewRecentReviews(allComments);
        renderNotifications(allComments);

        // Monthly table
        const monthlyBody = document.getElementById("monthlyTableBody");
        const monthly = data.monthlyReports || [];
        monthlyBody.innerHTML = monthly.length
          ? monthly
              .map(function (m) {
                return (
                  "<tr>" +
                  '<td class="fw-semibold">' + escapeHtml(m.month) + "</td>" +
                  "<td>" + m.count + "</td>" +
                  "<td>" + Number(m.averageRating || 0).toFixed(2) + " / 5</td>" +
                  "<td>" + Math.round(m.satisfactionPercentage || 0) + "%</td>" +
                  "</tr>"
                );
              })
              .join("")
          : '<tr><td colspan="4" class="text-center text-muted py-4">No monthly report data yet.</td></tr>';

        renderAnalysisDimensionCards(data);
        renderPerformanceSummary(data);
        renderCharts(data);
      } catch (err) {
        alertBox.className = "alert alert-danger border-0 rounded-3 small mb-3 d-flex align-items-center justify-content-between";
        alertBox.innerHTML =
          '<span><i class="bi bi-exclamation-triangle me-2"></i>' +
          escapeHtml(err.message || "Unable to load teacher analytics.") +
          '</span><button type="button" id="retryTeacherBtn" class="btn btn-sm btn-soft-back">Retry</button>';
        const retryBtn = document.getElementById("retryTeacherBtn");
        if (retryBtn) retryBtn.addEventListener("click", loadDashboard);
      } finally {
        if (loadingBar) loadingBar.classList.add("d-none");
      }
    }

    await loadDashboard();
  });
})(window, document);
