package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.repository.CaseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CaseServiceImpl implements CaseService {

    @Autowired
    private CaseRepository caseRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Case> listAll() {
        return caseRepository.findAll();
    }

    @Override
    @Transactional
    public Case save(Case caseEntity) {
        // Ensure the ID is trimmed or formatted if necessary
        if(caseEntity.getCaseId() != null) {
            caseEntity.setCaseId(caseEntity.getCaseId().trim());
        }
        
        // Ensure User is attached to avoid transient errors
        if (caseEntity.getRegisteredBy() != null) {
            // We need to merge the user if it's detached, but we can't merge just the user easily here
            // because CaseService doesn't own User. 
            // However, we can use EntityManager.getReference() style logic by relying on JpaRepository behavior.
            // If the user ID exists, Hibernate should handle it if we are merging the case.
            // But if we are persisting (new case), we might need to update the User reference.
        }
        
        return caseRepository.save(caseEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Case getById(String id) {
        return caseRepository.findById(id).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Case getByCaseNumber(Integer caseNumber) {
        if (caseNumber == null) {
            return null;
        }
        Case c = caseRepository.findByCaseNumber(caseNumber).orElse(null);
        if (c == null) {
            // Fallback to native query for ghost records
            c = caseRepository.findByCaseNumberNative(caseNumber).orElse(null);
        }
        return c;
    }

    @Override
    @Transactional(readOnly = true)
    public Case getLatestForUser(User user) {
        if (user == null) {
            return null;
        }
        return caseRepository.findTopByRegisteredByOrderByRegistrationDateDescCaseNumberDesc(user).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Case getByIdNative(String id) {
        if (id == null) return null;
        return caseRepository.findByIdNative(id).orElse(null);
    }

    @Override
    @Transactional
    public int updateCaseNative(Case c) {
        if (c == null || c.getCaseId() == null) return 0;
        return caseRepository.updateCaseNative(c.getCaseId(), c.getTitle(), c.getCaseDescription(), c.getCaseNumber(), c.getCaseType(), c.getCurrentStatus(), c.getLocation(), c.getRegistrationDate());
    }

    @Override
    @Transactional
    public void delete(String id) {
        System.out.println("=== DELETE OPERATION START ===");
        System.out.println("Attempting to delete case with ID: " + id);
        
        try {
            // First delete related records using native queries
            System.out.println("Step 1: Deleting related records...");
            int docsDeleted = caseRepository.deleteDocumentsByCaseId(id);
            int partiesDeleted = caseRepository.deletePartiesByCaseId(id);
            int evidencesDeleted = caseRepository.deleteEvidencesByCaseId(id);
            
            System.out.println("Deleted records: " + docsDeleted + " documents, " + partiesDeleted + " parties, " + evidencesDeleted + " evidences");
            
            // Then delete the case using native query
            System.out.println("Step 2: Deleting case record...");
            int result = caseRepository.deleteByIdNative(id);
            System.out.println("Native delete result: " + result + " rows affected");
            
            if (result == 0) {
                System.out.println("ERROR: Case not found with ID: " + id);
                throw new RuntimeException("Case not found with ID: " + id);
            }
            System.out.println("SUCCESS: Case deleted successfully");
            System.out.println("=== DELETE OPERATION END ===");
        } catch (Exception e) {
            System.out.println("=== DELETE ERROR ===");
            System.out.println("Delete failed for ID: " + id);
            System.out.println("Error type: " + e.getClass().getSimpleName());
            System.out.println("Error message: " + e.getMessage());
            e.printStackTrace();
            System.out.println("=== DELETE ERROR END ===");
            throw new RuntimeException("Failed to delete case with ID: " + id + ". Error: " + e.getMessage());
        }
    }

    @Override
    public int deleteByIdNative(String id) {
        return caseRepository.deleteByIdNative(id);
    }
}
