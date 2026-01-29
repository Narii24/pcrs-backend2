package com.PCRS.pcrs1.repository;

import com.PCRS.pcrs1.model.Party;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PartyRepository extends JpaRepository<Party, String> {
    @Query("SELECT p FROM Party p JOIN FETCH p.caseEntity c WHERE c.caseId = :caseId")
    List<Party> findAllByCaseId(@Param("caseId") String caseId);

    @Query("SELECT p FROM Party p LEFT JOIN FETCH p.caseEntity")
    List<Party> findAllWithCase();

    @Query("SELECT p FROM Party p LEFT JOIN FETCH p.caseEntity WHERE p.partyId = :id")
    Optional<Party> findByIdWithCase(@Param("id") String id);
}