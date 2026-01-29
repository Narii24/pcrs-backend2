package com.PCRS.pcrs1.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "\"InvestigatorLog\"", schema = "pcrsone")
public class InvestigatorLog {
    @Id
    @Column(name = "\"investigatorID\"")
    private String investigatorId;

    @ManyToOne
    @JoinColumn(name = "\"caseID\"", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Case caseEntity;

    @Column(name = "date")
    private LocalDate date = LocalDate.now();

    @Column(name = "update_details", nullable = false)
    private String updateDetails;

    public InvestigatorLog() {}

    public String getInvestigatorId() { return investigatorId; }
    public void setInvestigatorId(String investigatorId) { this.investigatorId = investigatorId; }

    public Case getCaseEntity() { return caseEntity; }
    public void setCaseEntity(Case caseEntity) { this.caseEntity = caseEntity; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getUpdateDetails() { return updateDetails; }
    public void setUpdateDetails(String updateDetails) { this.updateDetails = updateDetails; }
}