package com.PCRS.pcrs1.model;

import jakarta.persistence.*;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import java.time.LocalDateTime;

@Entity
@Table(name = "\"AssignedCase\"", schema = "pcrsone")
public class AssignedCase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Integer assignmentId;

    @ManyToOne
    @JoinColumn(name = "\"caseID\"", nullable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    private Case caseEntity;

    @ManyToOne
    @JoinColumn(name = "\"userID\"", nullable = false)
    @NotFound(action = NotFoundAction.IGNORE)
    private User user;

    @Column(name = "assigned_date")
    private LocalDateTime assignedDate = LocalDateTime.now();

    public AssignedCase() {}

    public Integer getAssignmentId() { return assignmentId; }
    public void setAssignmentId(Integer assignmentId) { this.assignmentId = assignmentId; }

    public Case getCaseEntity() { return caseEntity; }
    public void setCaseEntity(Case caseEntity) { this.caseEntity = caseEntity; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDateTime getAssignedDate() { return assignedDate; }
    public void setAssignedDate(LocalDateTime assignedDate) { this.assignedDate = assignedDate; }
}