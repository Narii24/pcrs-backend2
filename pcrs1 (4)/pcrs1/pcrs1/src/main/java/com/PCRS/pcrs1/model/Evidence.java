package com.PCRS.pcrs1.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

@Entity
@Table(name = "evidence", schema = "pcrsone")
public class Evidence {
    @Id
    @Column(name = "evidenceid")
    private String evidenceId;

    @ManyToOne(fetch = FetchType.EAGER) 
    @JoinColumn(name = "caseid", nullable = false) 
    @JsonBackReference
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    private Case caseEntity;

    @Column(name = "type")
    private String type;

    @Column(name = "description")
    private String description;

    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "collectedby")
    private User collectedBy;

    // --- Legacy/Duplicate Column Handling ---
    // The database appears to have both snake_case and lowercase columns (e.g., evidence_id AND evidenceid).
    // We map the primary fields to the lowercase ones (as requested by recent errors) 
    // and sync to the snake_case ones to satisfy NOT NULL constraints.

    @Column(name = "evidence_id")
    private String legacyEvidenceId;

    @Column(name = "case_id")
    private String legacyCaseId;

    @Column(name = "collected_by_investigator_id")
    private String legacyCollectedById;

    @PrePersist
    @PreUpdate
    public void syncLegacyColumns() {
        if (this.legacyEvidenceId == null) {
            this.legacyEvidenceId = this.evidenceId;
        }
        if (this.caseEntity != null) {
            this.legacyCaseId = this.caseEntity.getCaseId();
        }
        if (this.collectedBy != null) {
            this.legacyCollectedById = this.collectedBy.getUserId();
        }
    }
    // ----------------------------------------

    public Evidence() {}

    public String getEvidenceId() { return evidenceId; }
    public void setEvidenceId(String evidenceId) { this.evidenceId = evidenceId; }

    public Case getCaseEntity() { return caseEntity; }
    public void setCaseEntity(Case caseEntity) { this.caseEntity = caseEntity; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public User getCollectedBy() { return collectedBy; }
    public void setCollectedBy(User collectedBy) { this.collectedBy = collectedBy; }
}
