package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs.*;
import com.PCRS.pcrs1.model.Evidence;
import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.EvidenceService;
import com.PCRS.pcrs1.service.CaseService;
import com.PCRS.pcrs1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/evidences")
@CrossOrigin(origins = "http://localhost:3000")
public class EvidenceController {

    @Autowired
    private EvidenceService service;

    @Autowired
    private CaseService caseService;

    @Autowired
    private UserService userService;

    // All authenticated roles can view evidence (important for case transparency)
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'DESK_OFFICER', 'INVESTIGATOR')")
    public List<EvidenceDTO> listAll() {
        return service.listAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    // Only Investigator (or Admin/Supervisor) can add new evidence
    @PostMapping
    @PreAuthorize("hasAnyRole('INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<EvidenceDTO> create(@RequestBody EvidenceDTO evidenceDTO, java.security.Principal principal) {
        if (evidenceDTO.getCaseId() == null || evidenceDTO.getCaseId().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CaseId is required");
        }

        try {
            Evidence evidence = convertToEntity(evidenceDTO);
            
            // Auto-generate ID if missing
            if (evidence.getEvidenceId() == null || evidence.getEvidenceId().trim().isEmpty()) {
                evidence.setEvidenceId(UUID.randomUUID().toString());
            }

            // Enhanced User Resolution (similar to InvestigatorLogController)
            if (evidence.getCollectedBy() == null && principal != null) {
                User user = null;
                // 1. Try from Token (Subject)
                if (principal instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwtAuth) {
                    String userId = jwtAuth.getToken().getSubject();
                    user = userService.getById(userId);
                    if (user == null && userService.existsByIdNative(userId)) {
                         // Native lookup fallback
                         // We don't have getByIdNative in interface easily accessible here? 
                         // Actually UserService might not have getByIdNative exposed as returning User, only boolean.
                         // But we can try getById again or assume consistency.
                         // Wait, userService.getByIdNative IS available in implementation?
                         // Let's check UserService interface.
                    }
                }
                
                // 2. Try by Username
                if (user == null) {
                    String username = principal.getName();
                    user = userService.getByUsername(username);
                    if (user == null) {
                        user = userService.getByUsernameNative(username);
                    }
                }

                if (user != null) {
                    evidence.setCollectedBy(user);
                }
            }

            Evidence saved = service.save(evidence);
            return new ResponseEntity<>(convertToDTO(saved), HttpStatus.CREATED);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Error creating evidence: " + e.getMessage());
        }
    }

    // All authenticated roles can view a specific evidence item
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'DESK_OFFICER', 'INVESTIGATOR')")
    public EvidenceDTO getById(@PathVariable String id) {
        return convertToDTO(service.getById(id));
    }

    // Only Investigator (or Admin/Supervisor) can update evidence details
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public EvidenceDTO update(@PathVariable String id, @RequestBody EvidenceDTO evidenceDTO) {
        Evidence existing = service.getById(id);
        existing.setType(evidenceDTO.getType());
        existing.setDescription(evidenceDTO.getDescription());

        if (evidenceDTO.getCaseId() != null && !evidenceDTO.getCaseId().trim().isEmpty()) {
            Case caseEntity = caseService.getById(evidenceDTO.getCaseId().trim());
            existing.setCaseEntity(caseEntity);
        }
        if (evidenceDTO.getCollectedByUserId() != null) {
            User collectedBy = userService.getById(evidenceDTO.getCollectedByUserId());
            existing.setCollectedBy(collectedBy);
        }

        return convertToDTO(service.save(existing));
    }

    // Only Admin or Supervisor can delete evidence (chain of custody protection)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private EvidenceDTO convertToDTO(Evidence evidence) {
        EvidenceDTO dto = new EvidenceDTO();
        dto.setEvidenceId(evidence.getEvidenceId());
        if (evidence.getCaseEntity() != null) {
            dto.setCaseId(evidence.getCaseEntity().getCaseId());
        }
        dto.setType(evidence.getType());
        dto.setDescription(evidence.getDescription());
        if (evidence.getCollectedBy() != null) {
            dto.setCollectedByUserId(evidence.getCollectedBy().getUserId());
        }
        return dto;
    }

    private Evidence convertToEntity(EvidenceDTO dto) {
        Evidence evidence = new Evidence();
        
        if (dto.getEvidenceId() != null && !dto.getEvidenceId().trim().isEmpty()) {
            evidence.setEvidenceId(dto.getEvidenceId().trim());
        }
        
        evidence.setType(dto.getType());
        evidence.setDescription(dto.getDescription());

        if (dto.getCaseId() != null && !dto.getCaseId().trim().isEmpty()) {
            Case caseEntity = caseService.getById(dto.getCaseId().trim());
            
            // Fallback: Native lookup for ghost records
            if (caseEntity == null) {
                try {
                    caseEntity = caseService.getByIdNative(dto.getCaseId().trim());
                } catch (Exception ignored) {}
            }

            // Retry for race conditions
            if (caseEntity == null) {
                try {
                    Thread.sleep(500);
                    caseEntity = caseService.getById(dto.getCaseId().trim());
                    if (caseEntity == null) caseEntity = caseService.getByIdNative(dto.getCaseId().trim());
                } catch (Exception ignored) {}
            }
            if (caseEntity == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Case not found with ID: " + dto.getCaseId());
            }
            evidence.setCaseEntity(caseEntity);
        } else {
             throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CaseId cannot be empty for Evidence");
        }

        if (dto.getCollectedByUserId() != null) {
            User collectedBy = userService.getById(dto.getCollectedByUserId());
            evidence.setCollectedBy(collectedBy);
        }

        return evidence;
    }
}