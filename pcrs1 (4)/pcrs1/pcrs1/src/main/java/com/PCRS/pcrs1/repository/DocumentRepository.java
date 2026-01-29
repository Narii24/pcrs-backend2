package com.PCRS.pcrs1.repository;

import com.PCRS.pcrs1.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, String> {
    Optional<Document> findByDigitalFilePath(String digitalFilePath);
    Optional<Document> findByFileName(String fileName);
    List<Document> findByCaseEntity_CaseIdOrderByDateDesc(String caseId);
}
