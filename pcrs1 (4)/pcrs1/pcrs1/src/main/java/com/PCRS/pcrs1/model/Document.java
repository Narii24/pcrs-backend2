package com.PCRS.pcrs1.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "documents", schema = "pcrsone")
public class Document {

    @Id
    @Column(name = "document_id")
    private String documentId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "case_id", nullable = false)
    @org.hibernate.annotations.NotFound(action = org.hibernate.annotations.NotFoundAction.IGNORE)
    @JsonBackReference
    private Case caseEntity;

    @Column(name = "type_of_document")
    private String typeOfDocument;

    @Column(name = "document_upload", length = 1000)
    private String documentUpload;

    @Column(name = "view_the_uploaded_document", length = 1000)
    private String viewTheUploadedDocument;

    @Column(name = "date")
    private LocalDate date = LocalDate.now();

    @Column(name = "digital_file_path", length = 1000)
    private String digitalFilePath;

    @Column(name = "file_name", length = 500)
    private String fileName;

    @Column(name = "location_of_the_storage", length = 255)
    private String locationOfTheStorage;

    public Document() {}

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }

    public Case getCaseEntity() { return caseEntity; }
    public void setCaseEntity(Case caseEntity) { this.caseEntity = caseEntity; }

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
