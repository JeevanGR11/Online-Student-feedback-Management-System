package com.studentfeedback.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "feedback",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_student_teacher_subject_cycle",
            columnNames = {"student_id", "teacher_id", "subject_id", "evaluation_cycle"}
        )
    }
)
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "evaluation_cycle_id")
    private EvaluationCycle cycle;

    @Column(name = "evaluation_cycle", nullable = false, length = 40)
    private String evaluationCycle;

    @Column(name = "teaching_quality_rating", nullable = false)
    private int teachingQualityRating;

    @Column(name = "communication_rating", nullable = false)
    private int communicationRating;

    @Column(name = "subject_knowledge_rating", nullable = false)
    private int subjectKnowledgeRating;

    @Column(name = "interaction_rating", nullable = false)
    private int interactionRating;

    @Column(name = "overall_rating", nullable = false)
    private int overallRating;

    @Column(nullable = false, length = 1000)
    private String comments;

    @Column(nullable = false)
    private boolean anonymous = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getFeedbackId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Teacher getTeacher() { return teacher; }
    public void setTeacher(Teacher teacher) { this.teacher = teacher; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public EvaluationCycle getCycle() { return cycle; }
    public void setCycle(EvaluationCycle cycle) { this.cycle = cycle; }
    public String getEvaluationCycle() { return evaluationCycle; }
    public void setEvaluationCycle(String evaluationCycle) { this.evaluationCycle = evaluationCycle; }
    public int getTeachingQualityRating() { return teachingQualityRating; }
    public int getTeachingQuality() { return teachingQualityRating; }
    public void setTeachingQualityRating(int teachingQualityRating) { this.teachingQualityRating = teachingQualityRating; }
    public int getCommunicationRating() { return communicationRating; }
    public int getCommunication() { return communicationRating; }
    public void setCommunicationRating(int communicationRating) { this.communicationRating = communicationRating; }
    public int getSubjectKnowledgeRating() { return subjectKnowledgeRating; }
    public int getSubjectKnowledge() { return subjectKnowledgeRating; }
    public void setSubjectKnowledgeRating(int subjectKnowledgeRating) { this.subjectKnowledgeRating = subjectKnowledgeRating; }
    public int getInteractionRating() { return interactionRating; }
    public int getClassroomInteraction() { return interactionRating; }
    public void setInteractionRating(int interactionRating) { this.interactionRating = interactionRating; }
    public int getOverallRating() { return overallRating; }
    public void setOverallRating(int overallRating) { this.overallRating = overallRating; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public boolean isAnonymous() { return anonymous; }
    public void setAnonymous(boolean anonymous) { this.anonymous = anonymous; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSubmittedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
