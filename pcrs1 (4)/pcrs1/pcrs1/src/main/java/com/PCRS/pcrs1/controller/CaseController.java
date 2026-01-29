package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs;
import com.PCRS.pcrs1.dto.PcrsDTOs.CaseDTO;
import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.Document;
import com.PCRS.pcrs1.model.Evidence;
import com.PCRS.pcrs1.model.Party;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.CaseService;
import com.PCRS.pcrs1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;
import java.util.UUID;
import java.time.LocalDate; // Correct import for your DTO

@RestController
@RequestMapping("/api/cases")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
public class CaseController {

    @Autowired
    private CaseService caseService;

    @Autowired
    private UserService userService;

    @GetMapping("/test")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> test() {
        System.out.println("=== CASE CONTROLLER TEST ENDPOINT CALLED ===");
        return ResponseEntity.ok("Case controller is working!");
    }

    @DeleteMapping("/test/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> deleteTest(@PathVariable String id) {
        System.out.println("=== DELETE TEST ENDPOINT CALLED ===");
        System.out.println("Delete test ID: " + id);
        System.out.println("=== DELETE TEST ENDPOINT END ===");
        return ResponseEntity.ok("Delete test successful for ID: " + id);
    }

    // --- GET ALL ---
    @GetMapping
    public ResponseEntity<List<CaseDTO>> getAllCases() {
        List<Case> cases = caseService.listAll();
        List<CaseDTO> dtos = cases.stream()
                .map(this::convertToSummaryDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    // --- POST ---
    @PostMapping
    // Removed @Transactional to allow immediate user commit
    public ResponseEntity<CaseDTO> createCase(@RequestBody CaseDTO caseDTO, Principal principal) {
        if (caseDTO.getTitle() == null || caseDTO.getTitle().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        // --- UPSERT LOGIC (FIX FOR RECOVERY MODE) ---
        // Check if case exists by ID or Case Number before creating new
        Case existingCase = null;
        String rawId = caseDTO.getCaseId();
        if (rawId != null && !rawId.trim().isEmpty()) {
             String cleanId = rawId.trim();
             existingCase = caseService.getById(cleanId);
             
             if (existingCase == null) {
                 // Try parsing ID as number (e.g. C-123 or 123)
                 Integer extractedNum = null;
                 if (cleanId.matches("\\d+")) extractedNum = Integer.valueOf(cleanId);
                 else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) extractedNum = Integer.valueOf(cleanId.substring(2));
                 else if (cleanId.toUpperCase().startsWith("PCRS-") && cleanId.substring(5).matches("\\d+")) extractedNum = Integer.valueOf(cleanId.substring(5));
                 
                 if (extractedNum != null) {
                     existingCase = caseService.getByCaseNumber(extractedNum);
                 }
             }
        }
        
        // Also check by Case Number from body
        if (existingCase == null && caseDTO.getCaseNumber() != null) {
            existingCase = caseService.getByCaseNumber(caseDTO.getCaseNumber());
        }

        if (existingCase != null) {
            System.out.println("DEBUG: POST /cases detected existing case (ID: " + existingCase.getCaseId() + "). Switching to UPDATE logic.");
            
            // Update fields
            existingCase.setTitle(caseDTO.getTitle());
            if (caseDTO.getCaseNumber() != null) existingCase.setCaseNumber(caseDTO.getCaseNumber());
            if (caseDTO.getCaseType() != null) existingCase.setCaseType(caseDTO.getCaseType());
            if (caseDTO.getCaseDescription() != null) existingCase.setCaseDescription(caseDTO.getCaseDescription());
            if (caseDTO.getCurrentStatus() != null) existingCase.setCurrentStatus(caseDTO.getCurrentStatus());
            if (caseDTO.getLocation() != null) existingCase.setLocation(caseDTO.getLocation());
            if (caseDTO.getRegistrationDate() != null) existingCase.setRegistrationDate(caseDTO.getRegistrationDate());
            
            Case savedCase = caseService.save(existingCase);
            return ResponseEntity.ok(convertToDTO(savedCase));
        }
        // --- END UPSERT LOGIC ---

        String username = (principal != null) ? principal.getName() : "anonymous";
        User currentUser = null;
        String userIdFromToken = null;

        // Extract ID from token
        if (principal instanceof JwtAuthenticationToken jwtAuth) {
            userIdFromToken = jwtAuth.getToken().getSubject();
        }

        // 1. Try to find user NATIVELY first by ID (most reliable)
        if (userIdFromToken != null) {
            if (userService.existsByIdNative(userIdFromToken)) {
                 currentUser = userService.getById(userIdFromToken);
            }
        }

        // 2. If not found by ID, check by username (fallback)
        if (currentUser == null) {
            // Use NATIVE search to avoid Hibernate cache/filtering issues
            currentUser = userService.getByUsernameNative(username);
            if (currentUser != null && userIdFromToken != null && !userIdFromToken.equals(currentUser.getUserId())) {
                System.out.println("WARN: User found by username '" + username + "' with DB ID " + currentUser.getUserId() + 
                                   " but Token ID is " + userIdFromToken + ". Using DB ID to avoid unique constraint violation.");
            }
        }

        if (currentUser == null) {
            // User definitely doesn't exist in DB (neither by ID nor by Username). Create new one.
            currentUser = new User();
            String userId = userIdFromToken != null ? userIdFromToken : UUID.randomUUID().toString();
            
            currentUser.setUserId(userId);
            currentUser.setUsername(username);
            
            // Extract more details from token if available
            if (principal instanceof JwtAuthenticationToken jwtAuth) {
                 String givenName = jwtAuth.getToken().getClaimAsString("given_name");
                 String familyName = jwtAuth.getToken().getClaimAsString("family_name");
                 currentUser.setFirstName(givenName != null ? givenName : "System");
                 currentUser.setLastName(familyName != null ? familyName : "User");
            } else {
                currentUser.setFirstName("System");
                currentUser.setLastName("User");
            }
            
            currentUser.setRole("USER");
            currentUser.setPassword("EXTERNAL_AUTH");
            
            System.out.println("DEBUG: Saving new user NATIVELY " + userId);
            try {
                userService.insertUserNative(currentUser);
            } catch (Exception e) {
                System.err.println("DEBUG: Failed to save user NATIVELY: " + e.getMessage());
                // If it failed, maybe it was created in parallel OR exists but hidden? 
                // Try to fetch again NATIVELY
                User parallelUser = userService.getByUsernameNative(username);
                if (parallelUser != null) {
                    System.out.println("DEBUG: Recovered user " + parallelUser.getUserId() + " via native username search after failed insert.");
                    currentUser = parallelUser;
                } else {
                    System.err.println("CRITICAL: Insert failed AND Native lookup failed for username " + username);
                    throw e; // Rethrow if we really can't save or find it
                }
            }
            
            // Verify it exists NATIVELY
            if (!userService.existsByIdNative(currentUser.getUserId())) {
                System.err.println("CRITICAL ERROR: User was saved NATIVELY but not found in DB! ID: " + currentUser.getUserId());
                // Attempt one more time with a small delay
                try {
                    Thread.sleep(100);
                    // Try getting by username again, maybe ID mismatch?
                    User doubleCheck = userService.getByUsernameNative(username);
                    if (doubleCheck != null) {
                        currentUser = doubleCheck;
                    } else {
                        // Retry insert? No, if it failed once it will fail again or constraint violation
                    }
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        } else {
             // User found (either by ID or Username)
             System.out.println("DEBUG: Found existing user " + currentUser.getUserId());
             // Double check it really exists in DB to avoid FK violation (Bypass Hibernate Cache)
             if (!userService.existsByIdNative(currentUser.getUserId())) {
                 System.out.println("DEBUG: User object exists in CACHE but row missing in DB. Re-saving NATIVELY...");
                 try {
                     userService.insertUserNative(currentUser);
                 } catch (Exception e) {
                     System.err.println("WARN: Failed to re-save native user: " + e.getMessage());
                     // If fail, check if username exists with DIFFERENT ID
                     User mismatchUser = userService.getByUsernameNative(currentUser.getUsername());
                     if (mismatchUser != null) {
                         System.out.println("DEBUG: Switching to existing user ID " + mismatchUser.getUserId());
                         currentUser = mismatchUser;
                     }
                 }
             }
        }

        // Ensure we are using a User object that is attached or at least has the correct ID
        if (currentUser == null) {
             throw new RuntimeException("User processing failed completely.");
        }

        Case c = convertToEntity(caseDTO);
        
        // Match DTO: If date is missing, set to today
        if (c.getRegistrationDate() == null) {
            c.setRegistrationDate(LocalDate.now());
        }

        // CRITICAL FIX: Ensure the ID is set manually on the object if it's detached
        if (currentUser.getUserId() != null) {
             c.setRegisteredBy(currentUser); 
        } else {
             // Should never happen but safety check
             throw new RuntimeException("User object has no ID!");
        }
        
        try {
            Case savedCase = caseService.save(c);
            return new ResponseEntity<>(convertToDTO(savedCase), HttpStatus.CREATED);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
             System.err.println("ERROR SAVING CASE (Duplicate Key?): " + e.getMessage());
             e.printStackTrace();
             
             // --- RECOVERY LOGIC FOR DUPLICATE KEY ---
             // This usually happens if the "check if exists" logic above failed (maybe race condition or ID mismatch)
             // Try to force update one last time
             try {
                 System.out.println("DEBUG: Attempting recovery update for duplicate key...");
                 Case recoveryCase = null;
                 if (c.getCaseId() != null) recoveryCase = caseService.getById(c.getCaseId());
                 if (recoveryCase == null && c.getCaseNumber() != null) recoveryCase = caseService.getByCaseNumber(c.getCaseNumber());
                 
                 if (recoveryCase != null) {
                     // Update fields
                     recoveryCase.setTitle(c.getTitle());
                     recoveryCase.setCaseDescription(c.getCaseDescription());
                     // ... other fields
                     // Case updated = caseService.save(recoveryCase);
                     // Use Native Update for recovery to ensure it works
                     caseService.updateCaseNative(recoveryCase);
                     Case updated = caseService.getByIdNative(recoveryCase.getCaseId());
                     
                     return ResponseEntity.ok(convertToDTO(updated));
                 }
             } catch (Exception ex2) {
                 System.err.println("Recovery update also failed: " + ex2.getMessage());
             }
             
             throw e; // Rethrow original if recovery failed
        } catch (Exception e) {
            System.err.println("ERROR SAVING CASE: " + e.getMessage());
            e.printStackTrace(); // PRINT STACK TRACE TO CONSOLE
            
            // Check user again
            boolean userExists = userService.existsByIdNative(currentUser.getUserId());
            System.err.println("DEBUG: Does user " + currentUser.getUserId() + " exist NATIVELY? " + userExists);
            throw e;
        }
    }

    // --- GET BY ID OR NUMBER ---
    @GetMapping("/{identifier}")
    public ResponseEntity<CaseDTO> getCaseByIdentifier(@PathVariable String identifier) {
        Case foundCase = null;
        String cleanId = identifier != null ? identifier.trim() : "";

        // 1. Try as pure number
        if (cleanId.matches("\\d+")) {
            Integer caseNumber = Integer.valueOf(cleanId);
            foundCase = caseService.getByCaseNumber(caseNumber);
        }
        // 2. Try with prefixes (C- or PCRS-)
        else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) {
             Integer caseNumber = Integer.valueOf(cleanId.substring(2));
             foundCase = caseService.getByCaseNumber(caseNumber);
        }
        else if (cleanId.toUpperCase().startsWith("PCRS-") && cleanId.substring(5).matches("\\d+")) {
             Integer caseNumber = Integer.valueOf(cleanId.substring(5));
             foundCase = caseService.getByCaseNumber(caseNumber);
        }

        // 3. Fallback to UUID/ID lookup
        if (foundCase == null) {
            foundCase = caseService.getById(cleanId);
            // 4. Try native lookup for ghost records
            if (foundCase == null) {
                try {
                    foundCase = caseService.getByIdNative(cleanId);
                    if (foundCase != null) {
                         System.out.println("DEBUG: Found ghost record via native lookup: " + cleanId);
                    }
                } catch (Exception e) {
                    System.out.println("DEBUG: Native lookup failed for " + cleanId);
                }
            }
        }

        if (foundCase == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(convertToDTO(foundCase));
    }

    // --- PUT ---
    @PutMapping("/{id}")
    public ResponseEntity<CaseDTO> updateCase(@PathVariable String id, @RequestBody CaseDTO caseDTO) {
        boolean isNative = false; // Declare at the top to avoid scope issues
        String cleanId = id != null ? id.trim() : "";
        Case existingCase = caseService.getById(cleanId);
        
        // Try Native if standard fails (Fix for 404 errors on existing cases)
        if (existingCase == null) {
            existingCase = caseService.getByIdNative(cleanId);
            if (existingCase != null) {
                 System.out.println("DEBUG: Found case NATIVELY in PUT for ID: " + cleanId);
                 isNative = true;
            }
        }

        if (existingCase == null) {
            // Try to find by Case Number (e.g., if ID is passed as "C-12345" or "12345")
            Integer caseNum = null;
            if (cleanId.matches("\\d+")) {
                caseNum = Integer.valueOf(cleanId);
            } else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) {
                caseNum = Integer.valueOf(cleanId.substring(2));
            } else if (caseDTO.getCaseNumber() != null) {
                // Fallback: use body case number
                caseNum = caseDTO.getCaseNumber();
            }

            if (caseNum != null) {
                existingCase = caseService.getByCaseNumber(caseNum);
                if (existingCase != null) {
                    System.out.println("DEBUG: Found case by number " + caseNum + " (ID: " + existingCase.getCaseId() + ") after ID lookup failed.");
                }
            }
        }

        if (existingCase == null) {
            // Fallback: try to find by case number if available in DTO, just in case ID changed?
            // Or maybe the ID in URL has a typo?
            // For now, just return not found, but logging might help.
            System.out.println("DEBUG: Update failed. Case ID '" + cleanId + "' not found.");
            return ResponseEntity.notFound().build();
        }

        // Updating fields using the correct DTO types (Integer and LocalDate)
        existingCase.setTitle(caseDTO.getTitle());
        existingCase.setCaseNumber(caseDTO.getCaseNumber());
        existingCase.setCaseType(caseDTO.getCaseType());
        existingCase.setCaseDescription(caseDTO.getCaseDescription());
        existingCase.setCurrentStatus(caseDTO.getCurrentStatus());
        existingCase.setLocation(caseDTO.getLocation());

        if (caseDTO.getRegistrationDate() != null) {
            existingCase.setRegistrationDate(caseDTO.getRegistrationDate());
        }

        Case updatedCase = null;
        try {
            // If we found it natively, standard save() usually fails due to detached state or cache issues
            if (isNative) {
                System.out.println("DEBUG: Using Native Update for Case " + existingCase.getCaseId());
                caseService.updateCaseNative(existingCase);
                // Re-fetch to return (standard fetch might fail, so use native again)
                updatedCase = caseService.getByIdNative(existingCase.getCaseId());
            } else {
                updatedCase = caseService.save(existingCase);
            }
        } catch (Exception e) {
            System.err.println("WARN: Standard save failed in PUT. Attempting Native Update fallback. Error: " + e.getMessage());
            caseService.updateCaseNative(existingCase);
            updatedCase = caseService.getByIdNative(existingCase.getCaseId());
        }
        
        if (updatedCase == null) updatedCase = existingCase; // Fallback

        return ResponseEntity.ok(convertToDTO(updatedCase));
    }

    // --- DELETE ---
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('DESK_OFFICER', 'INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Void> deleteCase(@PathVariable String id) {
        caseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // --- MAPPING HELPERS ---

    private CaseDTO convertToSummaryDTO(Case c) {
        CaseDTO dto = new CaseDTO();
        dto.setCaseId(c.getCaseId());
        dto.setCaseNumber(c.getCaseNumber());
        dto.setTitle(c.getTitle());
        dto.setRegistrationDate(c.getRegistrationDate());
        dto.setCaseType(c.getCaseType());
        dto.setCaseDescription(c.getCaseDescription());
        dto.setCurrentStatus(c.getCurrentStatus());
        dto.setLocation(c.getLocation());
        
        if (c.getRegisteredBy() != null) {
            dto.setRegisteredByUserId(c.getRegisteredBy().getUserId());
        }
        
        if (c.getAssignedInvestigator() != null) {
            dto.setAssignedInvestigatorId(c.getAssignedInvestigator().getUserId());
            dto.setAssignedInvestigatorFirstName(c.getAssignedInvestigator().getFirstName());
            dto.setAssignedInvestigatorLastName(c.getAssignedInvestigator().getLastName());
        }
        return dto;
    }

    private CaseDTO convertToDTO(Case c) {
        CaseDTO dto = new CaseDTO();
        dto.setCaseId(c.getCaseId());
        dto.setCaseNumber(c.getCaseNumber()); // Matches Integer
        dto.setTitle(c.getTitle());
        dto.setRegistrationDate(c.getRegistrationDate()); // Matches LocalDate
        dto.setCaseType(c.getCaseType());
        dto.setCaseDescription(c.getCaseDescription());
        dto.setCurrentStatus(c.getCurrentStatus());
        dto.setLocation(c.getLocation());
        
        if (c.getRegisteredBy() != null) {
            dto.setRegisteredByUserId(c.getRegisteredBy().getUserId());
        }
        
        if (c.getAssignedInvestigator() != null) {
            dto.setAssignedInvestigatorId(c.getAssignedInvestigator().getUserId());
            dto.setAssignedInvestigatorFirstName(c.getAssignedInvestigator().getFirstName());
            dto.setAssignedInvestigatorLastName(c.getAssignedInvestigator().getLastName());
        }

        if (c.getParties() != null) {
            dto.setParties(c.getParties().stream().map(this::convertToPartyDTO).collect(Collectors.toList()));
        }
        
        if (c.getDocuments() != null) {
            dto.setDocuments(c.getDocuments().stream().map(this::convertToDocumentDTO).collect(Collectors.toList()));
        }

        if (c.getEvidences() != null) {
            dto.setEvidences(c.getEvidences().stream().map(this::convertToEvidenceDTO).collect(Collectors.toList()));
        }
        
        return dto;
    }

    private PcrsDTOs.PartyDTO convertToPartyDTO(Party p) {
        PcrsDTOs.PartyDTO dto = new PcrsDTOs.PartyDTO();
        dto.setPartyId(p.getPartyId());
        dto.setFullName(p.getFullName());
        dto.setPhoneNumber(p.getPhoneNumber() != null ? String.valueOf(p.getPhoneNumber()) : null);
        dto.setPartyType(p.getPartyType());
        dto.setCaseId(p.getCaseEntity() != null ? p.getCaseEntity().getCaseId() : null);
        return dto;
    }

    private PcrsDTOs.DocumentDTO convertToDocumentDTO(Document d) {
        PcrsDTOs.DocumentDTO dto = new PcrsDTOs.DocumentDTO();
        dto.setDocumentId(d.getDocumentId());
        dto.setCaseId(d.getCaseEntity() != null ? d.getCaseEntity().getCaseId() : null);
        dto.setTypeOfDocument(d.getTypeOfDocument());
        dto.setDocumentUpload(d.getDocumentUpload());
        dto.setViewTheUploadedDocument(d.getViewTheUploadedDocument());
        dto.setDate(d.getDate());
        dto.setDigitalFilePath(d.getDigitalFilePath());
        dto.setFileName(d.getFileName());
        dto.setLocationOfTheStorage(d.getLocationOfTheStorage());
        return dto;
    }

    private PcrsDTOs.EvidenceDTO convertToEvidenceDTO(Evidence e) {
        PcrsDTOs.EvidenceDTO dto = new PcrsDTOs.EvidenceDTO();
        dto.setEvidenceId(e.getEvidenceId());
        dto.setCaseId(e.getCaseEntity() != null ? e.getCaseEntity().getCaseId() : null);
        dto.setType(e.getType());
        dto.setDescription(e.getDescription());
        if (e.getCollectedBy() != null) {
            dto.setCollectedByUserId(e.getCollectedBy().getUserId());
        }
        return dto;
    }

    private Case convertToEntity(CaseDTO dto) {
        Case c = new Case();
        String rawId = dto.getCaseId();
        String caseId = (rawId != null && !rawId.trim().isEmpty()) ? rawId.trim() : UUID.randomUUID().toString();
        c.setCaseId(caseId);
        Integer caseNumber = dto.getCaseNumber();
        if (caseNumber == null) {
            String clean = caseId != null ? caseId.trim() : null;
            if (clean != null && !clean.isEmpty()) {
                Integer extractedNum = null;
                if (clean.matches("\\d+")) extractedNum = Integer.valueOf(clean);
                else if (clean.toUpperCase().startsWith("C-") && clean.substring(2).matches("\\d+")) extractedNum = Integer.valueOf(clean.substring(2));
                else if (clean.toUpperCase().startsWith("PCRS-") && clean.substring(5).matches("\\d+")) extractedNum = Integer.valueOf(clean.substring(5));
                caseNumber = extractedNum;
            }
        }
        c.setCaseNumber(caseNumber);
        c.setTitle(dto.getTitle() != null ? dto.getTitle().trim() : null);
        c.setCaseType(dto.getCaseType() != null ? dto.getCaseType().trim() : null);
        c.setCaseDescription(dto.getCaseDescription());
        c.setCurrentStatus(dto.getCurrentStatus() != null ? dto.getCurrentStatus().trim() : null);
        c.setLocation(dto.getLocation() != null ? dto.getLocation().trim() : null);
        c.setRegistrationDate(dto.getRegistrationDate());

        // Map Children
        if (dto.getParties() != null) {
            c.setParties(dto.getParties().stream()
                .map(p -> convertToPartyEntity(p, c))
                .collect(Collectors.toList()));
        }
        
        if (dto.getDocuments() != null) {
            c.setDocuments(dto.getDocuments().stream()
                .map(d -> convertToDocumentEntity(d, c))
                .collect(Collectors.toList()));
        }
        
        if (dto.getEvidences() != null) {
            c.setEvidences(dto.getEvidences().stream()
                .map(e -> convertToEvidenceEntity(e, c))
                .collect(Collectors.toList()));
        }

        return c;
    }

    private Party convertToPartyEntity(PcrsDTOs.PartyDTO dto, Case c) {
        Party p = new Party();
        p.setPartyId(dto.getPartyId() != null ? dto.getPartyId() : UUID.randomUUID().toString());
        p.setFullName(dto.getFullName());
        p.setPartyType(dto.getPartyType());
        
        if (dto.getPhoneNumber() != null) {
            String clean = dto.getPhoneNumber().replaceAll("\\D", "");
            if (!clean.isEmpty()) {
                try {
                    p.setPhoneNumber(Long.valueOf(clean));
                } catch (NumberFormatException e) {
                    // ignore invalid phone
                }
            }
        }
        
        p.setCaseEntity(c);
        return p;
    }

    private Document convertToDocumentEntity(PcrsDTOs.DocumentDTO dto, Case c) {
        Document d = new Document();
        d.setDocumentId(dto.getDocumentId() != null ? dto.getDocumentId() : UUID.randomUUID().toString());
        d.setTypeOfDocument(dto.getTypeOfDocument());
        d.setDocumentUpload(dto.getDocumentUpload());
        d.setViewTheUploadedDocument(dto.getViewTheUploadedDocument());
        d.setDate(dto.getDate());
        d.setDigitalFilePath(dto.getDigitalFilePath());
        d.setFileName(dto.getFileName());
        d.setLocationOfTheStorage(dto.getLocationOfTheStorage());
        d.setCaseEntity(c);
        return d;
    }

    private Evidence convertToEvidenceEntity(PcrsDTOs.EvidenceDTO dto, Case c) {
        Evidence e = new Evidence();
        e.setEvidenceId(dto.getEvidenceId() != null ? dto.getEvidenceId() : UUID.randomUUID().toString());
        e.setType(dto.getType());
        e.setDescription(dto.getDescription());
        // Note: CollectedBy user mapping is complex, skipping for now as DTO has ID only
        // Ideally we would look up user but avoiding DB calls inside entity conversion is better
        e.setCaseEntity(c);
        return e;
    }
}
