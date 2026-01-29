package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs.*;
import com.PCRS.pcrs1.model.AssignedCase;
import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.AssignedCaseService;
import com.PCRS.pcrs1.service.CaseService;
import com.PCRS.pcrs1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.security.Principal;

@RestController
@RequestMapping("/api/assignedcases")
@CrossOrigin(origins = "http://localhost:3000")
public class AssignedCaseController {

    private static final Logger logger = LoggerFactory.getLogger(AssignedCaseController.class);

    @Autowired
    private AssignedCaseService service;

    @Autowired
    private CaseService caseService;

    @Autowired
    private UserService userService;

    // All authenticated roles can view who is assigned to which case
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'DESK_OFFICER', 'INVESTIGATOR')")
    public List<AssignedCaseDTO> listAll() {
        return service.listAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public AssignedCaseDTO create(@RequestBody Map<String, Object> payload, Principal principal) {
        logger.info("Raw assignment payload: {}, principal={}", payload, principal != null ? principal.getName() : null);

        String caseId = findStringDeep(payload, "caseId", "caseID", "case_id", "caseIdentifier");
        Integer caseNumber = findIntegerDeep(payload, "caseNumber", "case_number");

        if (caseId == null && caseNumber == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing case identifier");
        }

        Case caseEntity = null;
        if (caseId != null && !caseId.isBlank()) {
            caseEntity = caseService.getById(caseId.trim());
            if (caseEntity == null) {
                // Try native lookup for ghost records
                try {
                    caseEntity = caseService.getByIdNative(caseId.trim());
                } catch (Exception e) {
                    logger.warn("Native lookup failed for ID {}: {}", caseId, e.getMessage());
                }
            }
        }
        if (caseEntity == null && caseNumber != null) {
            caseEntity = caseService.getByCaseNumber(caseNumber);
        }
        if (caseEntity == null && caseId != null) {
            // Try parsing ID as number (e.g. C-123 or 123)
            Integer extractedNum = null;
            String cleanId = caseId.trim();
            if (cleanId.matches("\\d+")) extractedNum = Integer.valueOf(cleanId);
            else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) extractedNum = Integer.valueOf(cleanId.substring(2));
            else if (cleanId.toUpperCase().startsWith("PCRS-") && cleanId.substring(5).matches("\\d+")) extractedNum = Integer.valueOf(cleanId.substring(5));

            if (extractedNum != null) {
                caseEntity = caseService.getByCaseNumber(extractedNum);
            }
        }

        if (caseEntity == null) {
            logger.error("Failed to find case with ID: {} or Number: {}", caseId, caseNumber);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid case identifier");
        }

        String investigatorIdentifier = findStringDeep(
                payload,
                "investigatorId",
                "investigator_id",
                "investigator",
                "investigatorUsername",
                "userId",
                "user_id",
                "username",
                "selectedInvestigator"
        );
        if (investigatorIdentifier == null || investigatorIdentifier.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing investigator identifier");
        }

        User user = resolveOrCreateUser(investigatorIdentifier.trim());

        AssignedCase assigned = new AssignedCase();
        assigned.setCaseEntity(caseEntity);
        assigned.setUser(user);

        AssignedCase saved = service.save(assigned);
        return convertToDTO(saved);
    }

    // All authenticated roles can view a specific assignment
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'DESK_OFFICER', 'INVESTIGATOR')")
    public AssignedCaseDTO getById(@PathVariable Integer id) {
        return convertToDTO(service.getById(id));
    }

    // Only Admin or Supervisor can reassign or change assignment details
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public AssignedCaseDTO update(@PathVariable Integer id, @RequestBody AssignedCaseDTO assignedDTO) {
        AssignedCase existing = service.getById(id);
        if (assignedDTO.getAssignedDate() != null) {
            existing.setAssignedDate(assignedDTO.getAssignedDate());
        }
        Case caseEntity = existing.getCaseEntity();
        if (assignedDTO.getCaseId() != null) {
            caseEntity = caseService.getById(assignedDTO.getCaseId());
            existing.setCaseEntity(caseEntity);
        }
        User user = existing.getUser();
        String userIdentifier = assignedDTO.getUserId() != null ? assignedDTO.getUserId() : assignedDTO.getInvestigatorId();
        if (userIdentifier != null) {
            user = resolveOrCreateUser(userIdentifier);
            existing.setUser(user);
        }
        if (caseEntity != null && user != null) {
            caseEntity.setAssignedInvestigator(user);
            caseService.save(caseEntity);
        }
        AssignedCase saved = service.save(existing);
        return convertToDTO(saved);
    }

    // Only Admin or Supervisor can remove an assignment
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private AssignedCaseDTO convertToDTO(AssignedCase assigned) {
        AssignedCaseDTO dto = new AssignedCaseDTO();
        dto.setAssignmentId(assigned.getAssignmentId());
        if (assigned.getCaseEntity() != null) {
            dto.setCaseId(assigned.getCaseEntity().getCaseId());
            dto.setCaseNumber(assigned.getCaseEntity().getCaseNumber());
        }
        if (assigned.getUser() != null) {
            dto.setUserId(assigned.getUser().getUserId());
        }
        dto.setAssignedDate(assigned.getAssignedDate());
        return dto;
    }

    private AssignedCase convertToEntity(AssignedCaseDTO dto) {
        AssignedCase assigned = new AssignedCase();
        if (dto.getAssignedDate() != null) {
            assigned.setAssignedDate(dto.getAssignedDate());
        }
        Case caseEntity = null;
        if (dto.getCaseId() != null) {
            caseEntity = caseService.getById(dto.getCaseId());
        }
        if (caseEntity == null && dto.getCaseNumber() != null) {
            caseEntity = caseService.getByCaseNumber(dto.getCaseNumber());
        }
        if (caseEntity != null) {
            assigned.setCaseEntity(caseEntity);
        }
        String userIdentifier = dto.getUserId() != null ? dto.getUserId() : dto.getInvestigatorId();
        User user = null;
        if (userIdentifier != null) {
            user = resolveOrCreateUser(userIdentifier);
            assigned.setUser(user);
        }
        if (caseEntity == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid case identifier");
        }
        caseEntity.setAssignedInvestigator(user);
        caseService.save(caseEntity);
        return assigned;
    }

    private String findStringDeep(Object source, String... keys) {
        if (source == null || keys == null || keys.length == 0) {
            return null;
        }
        if (source instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object keyObj = entry.getKey();
                if (keyObj == null) {
                    continue;
                }
                String key = keyObj.toString();
                for (String target : keys) {
                    if (key.equals(target) || key.equalsIgnoreCase(target)) {
                        Object value = entry.getValue();
                        if (value != null) {
                            return value.toString();
                        }
                    }
                }
            }
            for (Object value : map.values()) {
                String found = findStringDeep(value, keys);
                if (found != null) {
                    return found;
                }
            }
        } else if (source instanceof Iterable<?> iterable) {
            for (Object value : iterable) {
                String found = findStringDeep(value, keys);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private Integer findIntegerDeep(Object source, String... keys) {
        String value = findStringDeep(source, keys);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private User resolveOrCreateUser(String identifier) {
        User user = userService.getById(identifier);
        if (user != null) {
            return user;
        }
        user = userService.getByUsername(identifier);
        if (user != null) {
            return user;
        }
        User newUser = new User();
        newUser.setUserId(UUID.randomUUID().toString());
        newUser.setUsername(identifier);
        newUser.setFirstName(identifier);
        newUser.setLastName("Investigator");
        newUser.setRole("INVESTIGATOR");
        newUser.setPassword("EXTERNAL_AUTH");
        return userService.save(newUser);
    }
}
