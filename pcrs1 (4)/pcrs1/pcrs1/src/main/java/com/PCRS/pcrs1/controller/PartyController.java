package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs.PartyDTO;
import com.PCRS.pcrs1.model.Party;
import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.service.PartyService;
import com.PCRS.pcrs1.service.CaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/parties")
@CrossOrigin(origins = "http://localhost:3000")
public class PartyController {

    @Autowired
    private PartyService partyService;

    @Autowired
    private CaseService caseService;

    @GetMapping
    public ResponseEntity<List<PartyDTO>> getAllParties(@RequestParam(required = false) String caseId) {
        List<Party> parties;
        if (caseId != null && !caseId.isEmpty()) {
            parties = partyService.listByCaseId(caseId);
        } else {
            parties = partyService.listAll();
        }
        return ResponseEntity.ok(parties.stream()
                .map(this::convertToDTO).collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<?> createParty(@RequestBody PartyDTO dto) {
        System.out.println("=== PARTY CREATION DEBUG ===");
        System.out.println("Party DTO received: " + dto);
        System.out.println("=== PARTY CREATION DEBUG END ===");
        
        try {
            Party party = new Party();
            party.setPartyId(dto.getPartyId());
            party.setFullName(dto.getFullName());
            
            if (dto.getPhoneNumber() != null) {
                try {
                    // Remove non-digit characters for DB storage
                    String numeric = dto.getPhoneNumber().replaceAll("\\D", "");
                    if (!numeric.isEmpty()) {
                        party.setPhoneNumber(Long.parseLong(numeric));
                    }
                } catch (NumberFormatException e) {
                    // Ignore or set null
                }
            }
            
            party.setPartyType(dto.getPartyType());
            
            // Handle case association
            if (dto.getCaseId() != null && !dto.getCaseId().trim().isEmpty()) {
                String caseId = dto.getCaseId().trim();
                Case caseEntity = caseService.getById(caseId);
                
                // If not found, try native lookup
                if (caseEntity == null) {
                    caseEntity = caseService.getByIdNative(caseId);
                }
                
                // If still not found, try case number parsing
                if (caseEntity == null) {
                    Integer extractedNum = null;
                    if (caseId.matches("\\d+")) {
                        extractedNum = Integer.valueOf(caseId);
                    } else if (caseId.toUpperCase().startsWith("C-") && caseId.substring(2).matches("\\d+")) {
                        extractedNum = Integer.valueOf(caseId.substring(2));
                    }
                    
                    if (extractedNum != null) {
                        caseEntity = caseService.getByCaseNumber(extractedNum);
                    }
                }
                
                if (caseEntity != null) {
                    party.setCaseEntity(caseEntity);
                    System.out.println("Found case for party: " + caseEntity.getCaseId());
                } else {
                    System.out.println("WARNING: Case not found for party: " + caseId);
                }
            }
            
            Party saved = partyService.save(party);
            System.out.println("=== PARTY SAVE DEBUG ===");
            System.out.println("Saved party ID: " + saved.getPartyId());
            System.out.println("Saved party name: " + saved.getFullName());
            System.out.println("Saved party case ID: " + (saved.getCaseEntity() != null ? saved.getCaseEntity().getCaseId() : "NULL"));
            System.out.println("=== PARTY SAVE DEBUG END ===");
            
            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDTO(saved));
        } catch (Exception e) {
            System.out.println("=== PARTY CREATION ERROR ===");
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.out.println("=== PARTY CREATION ERROR END ===");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create party: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateParty(@PathVariable String id, @RequestBody PartyDTO dto) {
        Party existing = partyService.getById(id);
        if (existing == null) return ResponseEntity.notFound().build();

        existing.setFullName(dto.getFullName());
        
        if (dto.getPhoneNumber() != null) {
            try {
                String numeric = dto.getPhoneNumber().replaceAll("\\D", "");
                if (!numeric.isEmpty()) {
                    existing.setPhoneNumber(Long.parseLong(numeric));
                }
            } catch (NumberFormatException e) {
                // Ignore
            }
        }
        
        existing.setPartyType(dto.getPartyType());

        // If caseId is changed, re-link
        if (dto.getCaseId() != null) {
            Case c = caseService.getById(dto.getCaseId());
            if (c != null) existing.setCaseEntity(c);
        }

        return ResponseEntity.ok(convertToDTO(partyService.save(existing)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteParty(@PathVariable String id) {
        partyService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private PartyDTO convertToDTO(Party p) {
        PartyDTO d = new PartyDTO();
        d.setPartyId(p.getPartyId());
        d.setFullName(p.getFullName());
        if (p.getPhoneNumber() != null) {
            d.setPhoneNumber(String.valueOf(p.getPhoneNumber()));
        }
        d.setPartyType(p.getPartyType());
        if (p.getCaseEntity() != null) d.setCaseId(p.getCaseEntity().getCaseId());
        return d;
    }
}