package com.PCRS.pcrs1.repository;

import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Optional;

public interface CaseRepository extends JpaRepository<Case, String> {
    Optional<Case> findByCaseNumber(Integer caseNumber);
    Optional<Case> findTopByRegisteredByOrderByRegistrationDateDescCaseNumberDesc(User registeredBy);

    @Query(value = "SELECT * FROM pcrsone.cases WHERE case_id = :id", nativeQuery = true)
    Optional<Case> findByIdNative(@Param("id") String id);

    @Query(value = "SELECT * FROM pcrsone.cases WHERE case_number = :num", nativeQuery = true)
    Optional<Case> findByCaseNumberNative(@Param("num") Integer num);

    @Modifying
    @Transactional
    @Query(value = "UPDATE pcrsone.cases SET title = :title, case_description = :desc, case_number = :num, case_type = :type, current_status = :status, location = :loc, registration_date = :date WHERE case_id = :id", nativeQuery = true)
    int updateCaseNative(@Param("id") String id, 
                         @Param("title") String title, 
                         @Param("desc") String desc, 
                         @Param("num") Integer num, 
                         @Param("type") String type, 
                         @Param("status") String status, 
                         @Param("loc") String loc, 
                         @Param("date") LocalDate date);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM pcrsone.cases WHERE case_id = :id", nativeQuery = true)
    int deleteByIdNative(@Param("id") String id);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM pcrsone.documents WHERE case_id = :caseId", nativeQuery = true)
    int deleteDocumentsByCaseId(@Param("caseId") String caseId);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM pcrsone.parties WHERE case_id = :caseId", nativeQuery = true)
    int deletePartiesByCaseId(@Param("caseId") String caseId);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM pcrsone.evidences WHERE case_id = :caseId", nativeQuery = true)
    int deleteEvidencesByCaseId(@Param("caseId") String caseId);
}
