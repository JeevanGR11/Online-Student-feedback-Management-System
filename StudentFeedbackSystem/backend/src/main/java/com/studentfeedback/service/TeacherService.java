package com.studentfeedback.service;

import com.studentfeedback.entity.Feedback;
import com.studentfeedback.entity.SubjectAssignment;
import com.studentfeedback.entity.Teacher;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.FeedbackRepository;
import com.studentfeedback.repository.SubjectAssignmentRepository;
import com.studentfeedback.repository.TeacherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class TeacherService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final TeacherRepository teacherRepository;
    private final SubjectAssignmentRepository assignmentRepository;
    private final FeedbackRepository feedbackRepository;

    public TeacherService(
        TeacherRepository teacherRepository,
        SubjectAssignmentRepository assignmentRepository,
        FeedbackRepository feedbackRepository
    ) {
        this.teacherRepository = teacherRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard(String userId) {
        Teacher teacher = teacherRepository.findByUserUserIdIgnoreCase(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found for " + userId));

        List<Feedback> feedbacks = feedbackRepository.findByTeacherIdOrderByCreatedAtDesc(teacher.getId());
        List<SubjectAssignment> assignments = assignmentRepository.findByTeacherId(teacher.getId());

        int total = feedbacks.size();
        double overallAvg = total == 0 ? 0.0 : feedbacks.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0);
        long satisfiedCount = feedbacks.stream().filter(f -> f.getOverallRating() >= 4).count();
        double satisfactionPct = total == 0 ? 0.0 : (satisfiedCount * 100.0) / total;

        Map<String, Double> criteriaAverages = new LinkedHashMap<>();
        criteriaAverages.put("teachingQuality", avg(feedbacks, Feedback::getTeachingQualityRating));
        criteriaAverages.put("communication", avg(feedbacks, Feedback::getCommunicationRating));
        criteriaAverages.put("subjectKnowledge", avg(feedbacks, Feedback::getSubjectKnowledgeRating));
        criteriaAverages.put("interaction", avg(feedbacks, Feedback::getInteractionRating));

        Map<String, Long> distribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            final int s = star;
            distribution.put(String.valueOf(star), feedbacks.stream().filter(f -> f.getOverallRating() == s).count());
        }

        Map<Long, List<Feedback>> bySubject = new LinkedHashMap<>();
        for (SubjectAssignment a : assignments) {
            bySubject.putIfAbsent(a.getSubject().getId(), new ArrayList<>());
        }
        for (Feedback f : feedbacks) {
            bySubject.computeIfAbsent(f.getSubject().getId(), k -> new ArrayList<>()).add(f);
        }

        List<Map<String, Object>> subjectBreakdown = new ArrayList<>();
        for (Map.Entry<Long, List<Feedback>> entry : bySubject.entrySet()) {
            List<Feedback> list = entry.getValue();
            var assign = assignments.stream()
                .filter(a -> a.getSubject().getId().equals(entry.getKey()))
                .findFirst().orElse(null);

            String code;
            String name;
            int semester;
            String departmentName;
            if (assign != null) {
                code = assign.getSubject().getCode();
                name = assign.getSubject().getName();
                semester = assign.getSubject().getSemester();
                departmentName = assign.getSubject().getDepartment().getName();
            } else if (!list.isEmpty()) {
                var sub = list.get(0).getSubject();
                code = sub.getCode();
                name = sub.getName();
                semester = sub.getSemester();
                departmentName = sub.getDepartment().getName();
            } else {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subjectCode", code);
            row.put("subjectName", name);
            row.put("semester", semester);
            row.put("departmentName", departmentName);
            row.put("feedbackCount", list.size());
            row.put("teachingQualityAvg", avg(list, Feedback::getTeachingQualityRating));
            row.put("communicationAvg", avg(list, Feedback::getCommunicationRating));
            row.put("subjectKnowledgeAvg", avg(list, Feedback::getSubjectKnowledgeRating));
            row.put("interactionAvg", avg(list, Feedback::getInteractionRating));
            row.put("overallAvg", avg(list, Feedback::getOverallRating));
            subjectBreakdown.add(row);
        }

        // Anonymous comments: STRICTLY NO student identity fields
        List<Map<String, Object>> anonymousComments = new ArrayList<>();
        for (Feedback f : feedbacks) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", f.getId());
            c.put("subjectCode", f.getSubject().getCode());
            c.put("subjectName", f.getSubject().getName());
            c.put("evaluationCycle", f.getEvaluationCycle());
            c.put("overallRating", f.getOverallRating());
            c.put("comments", f.getComments());
            c.put("createdAt", f.getCreatedAt().toString());
            anonymousComments.add(c);
        }

        Map<String, List<Feedback>> byMonth = new TreeMap<>();
        for (Feedback f : feedbacks) {
            String month = MONTH_FMT.format(f.getCreatedAt());
            byMonth.computeIfAbsent(month, k -> new ArrayList<>()).add(f);
        }
        List<Map<String, Object>> monthlyReports = new ArrayList<>();
        for (Map.Entry<String, List<Feedback>> e : byMonth.entrySet()) {
            List<Feedback> mList = e.getValue();
            long mSatisfied = mList.stream().filter(f -> f.getOverallRating() >= 4).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", e.getKey());
            m.put("count", mList.size());
            m.put("averageRating", avg(mList, Feedback::getOverallRating));
            m.put("satisfactionPercentage", (mSatisfied * 100.0) / mList.size());
            monthlyReports.add(m);
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", teacher.getId());
        profile.put("userId", teacher.getUser().getUserId());
        profile.put("fullName", teacher.getUser().getFullName());
        profile.put("email", teacher.getUser().getEmail());
        profile.put("departmentName", teacher.getDepartment().getName());
        profile.put("designation", teacher.getDesignation());
        profile.put("specialization", teacher.getSpecialization());
        profile.put("phoneNumber", teacher.getPhoneNumber());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("profile", profile);
        response.put("overallRating", round2(overallAvg));
        response.put("totalFeedback", total);
        response.put("satisfactionPercentage", round2(satisfactionPct));
        response.put("criteriaAverages", criteriaAverages);
        response.put("ratingDistribution", distribution);
        response.put("subjectBreakdown", subjectBreakdown);
        response.put("anonymousComments", anonymousComments);
        response.put("monthlyReports", monthlyReports);
        return response;
    }

    private double avg(List<Feedback> list, java.util.function.ToIntFunction<Feedback> fn) {
        if (list.isEmpty()) return 0.0;
        return round2(list.stream().mapToInt(fn).average().orElse(0.0));
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
