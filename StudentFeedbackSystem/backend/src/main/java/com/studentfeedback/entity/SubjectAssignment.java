package com.studentfeedback.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "subject_assignments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_teacher_subject_cycle",
            columnNames = {"teacher_id", "subject_id", "evaluation_cycle"}
        )
    }
)
public class SubjectAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getAssignmentId() { return id; }
    public Teacher getTeacher() { return teacher; }
    public void setTeacher(Teacher teacher) { this.teacher = teacher; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public EvaluationCycle getCycle() { return cycle; }
    public void setCycle(EvaluationCycle cycle) { this.cycle = cycle; }
    public String getEvaluationCycle() { return evaluationCycle; }
    public void setEvaluationCycle(String evaluationCycle) { this.evaluationCycle = evaluationCycle; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
