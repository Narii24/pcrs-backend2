package com.PCRS.pcrs1.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


public class PcrsDTOs {

    public static class UserDTO {
        private String userId;
        private String firstName;
        private String lastName;
        private String username;
        private String role;
        private LocalDateTime createdAt;
        private Boolean isActive;

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public Boolean getIsActive() { return isActive; }
        public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    }

    public static class CaseDTO {
        private String caseId;
        private Integer caseNumber;
        private String title;
        private LocalDate registrationDate;
        private String caseType;
        private String caseDescription;
        private String currentStatus;
        private String location;
        private String registeredByUserId;
        private String assignedInvestigatorId;
        private String assignedInvestigatorFirstName;
        private String assignedInvestigatorLastName;
        private List<PartyDTO> parties;
        private List<DocumentDTO> documents;
        private List<EvidenceDTO> evidences;

        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public Integer getCaseNumber() { return caseNumber; }
        public void setCaseNumber(Integer caseNumber) { this.caseNumber = caseNumber; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public LocalDate getRegistrationDate() { return registrationDate; }
        public void setRegistrationDate(LocalDate registrationDate) { this.registrationDate = registrationDate; }
        public String getCaseType() { return caseType; }
        public void setCaseType(String caseType) { this.caseType = caseType; }
        public String getCaseDescription() { return caseDescription; }
        public void setCaseDescription(String caseDescription) { this.caseDescription = caseDescription; }
        public String getCurrentStatus() { return currentStatus; }
        public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getRegisteredByUserId() { return registeredByUserId; }
        public void setRegisteredByUserId(String registeredByUserId) { this.registeredByUserId = registeredByUserId; }
        public String getAssignedInvestigatorId() { return assignedInvestigatorId; }
        public void setAssignedInvestigatorId(String assignedInvestigatorId) { this.assignedInvestigatorId = assignedInvestigatorId; }
        public String getAssignedInvestigatorFirstName() { return assignedInvestigatorFirstName; }
        public void setAssignedInvestigatorFirstName(String assignedInvestigatorFirstName) { this.assignedInvestigatorFirstName = assignedInvestigatorFirstName; }
        public String getAssignedInvestigatorLastName() { return assignedInvestigatorLastName; }
        public void setAssignedInvestigatorLastName(String assignedInvestigatorLastName) { this.assignedInvestigatorLastName = assignedInvestigatorLastName; }

        public List<PartyDTO> getParties() { return parties; }
        public void setParties(List<PartyDTO> parties) { this.parties = parties; }
        public List<DocumentDTO> getDocuments() { return documents; }
        public void setDocuments(List<DocumentDTO> documents) { this.documents = documents; }
        public List<EvidenceDTO> getEvidences() { return evidences; }
        public void setEvidences(List<EvidenceDTO> evidences) { this.evidences = evidences; }
    }

    public static class DocumentDTO {
        private String documentId;
        private String caseId;
        private String typeOfDocument;
        private String documentUpload;
        private String viewTheUploadedDocument;
        private LocalDate date;
        private String digitalFilePath;
        private String fileName;
        private String locationOfTheStorage;

        public String getDocumentId() { return documentId; }
        public void setDocumentId(String documentId) { this.documentId = documentId; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public String getTypeOfDocument() { return typeOfDocument; }
        public void setTypeOfDocument(String typeOfDocument) { this.typeOfDocument = typeOfDocument; }
        public String getDocumentUpload() { return documentUpload; }
        public void setDocumentUpload(String documentUpload) { this.documentUpload = documentUpload; }
        public String getViewTheUploadedDocument() { return viewTheUploadedDocument; }
        public void setViewTheUploadedDocument(String viewTheUploadedDocument) { this.viewTheUploadedDocument = viewTheUploadedDocument; }
        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public String getDigitalFilePath() { return digitalFilePath; }
        public void setDigitalFilePath(String digitalFilePath) { this.digitalFilePath = digitalFilePath; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getLocationOfTheStorage() { return locationOfTheStorage; }
        public void setLocationOfTheStorage(String locationOfTheStorage) { this.locationOfTheStorage = locationOfTheStorage; }
    }

    public static class EvidenceDTO {
        private String evidenceId;
        private String caseId;
        private String type;
        private String description;
        private String collectedByUserId;

        public String getEvidenceId() { return evidenceId; }
        public void setEvidenceId(String evidenceId) { this.evidenceId = evidenceId; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCollectedByUserId() { return collectedByUserId; }
        public void setCollectedByUserId(String collectedByUserId) { this.collectedByUserId = collectedByUserId; }
    }

    public static class InvestigatorLogDTO {
        private String investigatorId;
        private String caseId;
        private LocalDate date;
        private String updateDetails;

        public String getInvestigatorId() { return investigatorId; }
        public void setInvestigatorId(String investigatorId) { this.investigatorId = investigatorId; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public String getUpdateDetails() { return updateDetails; }
        public void setUpdateDetails(String updateDetails) { this.updateDetails = updateDetails; }
    }

    public static class PartyDTO {
        private String partyId;
        private String fullName;
        private String phoneNumber;
        private String partyType;
        private String caseId;

        public String getPartyId() { return partyId; }
        public void setPartyId(String partyId) { this.partyId = partyId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPhoneNumber() { return phoneNumber; }
        public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
        public String getPartyType() { return partyType; }
        public void setPartyType(String partyType) { this.partyType = partyType; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
    }

    public static class AssignedCaseDTO {
        private Integer assignmentId;
        private String caseId;
        private Integer caseNumber;
        private String userId;
        private String investigatorId;
        private LocalDateTime assignedDate;

        public Integer getAssignmentId() { return assignmentId; }
        public void setAssignmentId(Integer assignmentId) { this.assignmentId = assignmentId; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public Integer getCaseNumber() { return caseNumber; }
        public void setCaseNumber(Integer caseNumber) { this.caseNumber = caseNumber; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getInvestigatorId() { return investigatorId; }
        public void setInvestigatorId(String investigatorId) { this.investigatorId = investigatorId; }
        public LocalDateTime getAssignedDate() { return assignedDate; }
        public void setAssignedDate(LocalDateTime assignedDate) { this.assignedDate = assignedDate; }
    }
}
