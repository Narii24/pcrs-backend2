package com.PCRS.pcrs1.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;

@Entity
@Table(name = "party_records", schema = "pcrsone")
public class Party {

    @Id
    @Column(name = "party_id")
    private String partyId;

    @Column(name = "name")
    private String fullName;

    @Column(name = "contact_info")
    private Long phoneNumber;

    @Column(name = "role")
    private String partyType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "case_id")
    @NotFound(action = NotFoundAction.IGNORE)
    @JsonBackReference
    private Case caseEntity;

    public Party() {
    }

    public Party(String partyId, String fullName, Long phoneNumber, String partyType, Case caseEntity) {
        this.partyId = partyId;
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.partyType = partyType;
        this.caseEntity = caseEntity;
    }

    public String getPartyId() {
        return partyId;
    }

    public void setPartyId(String partyId) {
        this.partyId = partyId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Long getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(Long phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getPartyType() {
        return partyType;
    }

    public void setPartyType(String partyType) {
        this.partyType = partyType;
    }

    public Case getCaseEntity() {
        return caseEntity;
    }

    public void setCaseEntity(Case caseEntity) {
        this.caseEntity = caseEntity;
    }
}
