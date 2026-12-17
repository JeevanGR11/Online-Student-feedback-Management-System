/**
 * Central Spring Boot REST API Service for Online Student Feedback Management System
 */
(function (window) {
  function req(path, method, body) {
    const opts = { method: method || "GET" };
    if (body !== undefined) {
      opts.body = JSON.stringify(body);
    }
    return window.SFMS.apiFetch(path, opts);
  }

  window.SFMSApi = {
    auth: {
      login: function (payload) { return req("/auth/login", "POST", payload); },
      register: function (payload) { return req("/auth/register", "POST", payload); },
      registerStudent: function (payload) { return req("/auth/register/student", "POST", payload); },
      registerTeacher: function (payload) { return req("/auth/register/teacher", "POST", payload); },
    },
    student: {
      getDashboard: function () { return req("/student/dashboard", "GET"); },
      submitFeedback: function (payload) { return req("/feedback", "POST", payload); },
    },
    teacher: {
      getDashboard: function () { return req("/teacher/dashboard", "GET"); },
      getFeedbackByTeacher: function (teacherId) { return req("/feedback/teacher/" + teacherId, "GET"); },
    },
    admin: {
      getDashboard: function () { return req("/admin/dashboard", "GET"); },
      changePassword: function (payload) { return req("/admin/change-password", "POST", payload); },
      listUsers: function () { return req("/admin/users", "GET"); },
      getUserDetails: function (id) { return req("/admin/users/" + id, "GET"); },
      approveUser: function (id) { return req("/admin/users/" + id + "/approve", "PUT"); },
      rejectUser: function (id) { return req("/admin/users/" + id + "/reject", "PUT"); },
      activateUser: function (id) { return req("/admin/users/" + id + "/activate", "PUT"); },
      deactivateUser: function (id) { return req("/admin/users/" + id + "/deactivate", "PUT"); },
    },
    students: {
      list: function () { return req("/students", "GET"); },
      getById: function (id) { return req("/students/" + id, "GET"); },
      create: function (payload) { return req("/students", "POST", payload); },
      update: function (id, payload) { return req("/students/" + id, "PUT", payload); },
      remove: function (id) { return req("/students/" + id, "DELETE"); },
    },
    teachers: {
      list: function () { return req("/teachers", "GET"); },
      getById: function (id) { return req("/teachers/" + id, "GET"); },
      create: function (payload) { return req("/teachers", "POST", payload); },
      update: function (id, payload) { return req("/teachers/" + id, "PUT", payload); },
      remove: function (id) { return req("/teachers/" + id, "DELETE"); },
    },
    departments: {
      list: function () { return req("/departments", "GET"); },
      create: function (payload) { return req("/departments", "POST", payload); },
      update: function (id, payload) { return req("/departments/" + id, "PUT", payload); },
      remove: function (id) { return req("/departments/" + id, "DELETE"); },
    },
    subjects: {
      list: function () { return req("/subjects", "GET"); },
      create: function (payload) { return req("/subjects", "POST", payload); },
      update: function (id, payload) { return req("/subjects/" + id, "PUT", payload); },
      remove: function (id) { return req("/subjects/" + id, "DELETE"); },
    },
    assignments: {
      list: function () { return req("/assignments", "GET"); },
      create: function (payload) { return req("/assignments", "POST", payload); },
      remove: function (id) { return req("/assignments/" + id, "DELETE"); },
    },
    feedback: {
      listAll: function () { return req("/feedback", "GET"); },
      getById: function (id) { return req("/feedback/" + id, "GET"); },
      getByStudent: function (studentId) { return req("/feedback/student/" + studentId, "GET"); },
      getByTeacher: function (teacherId) { return req("/feedback/teacher/" + teacherId, "GET"); },
      getBySubject: function (subjectId) { return req("/feedback/subject/" + subjectId, "GET"); },
      getAnalytics: function () { return req("/feedback/analytics", "GET"); },
      remove: function (id) { return req("/admin/feedback/" + id, "DELETE"); },
    },
  };
})(window);
