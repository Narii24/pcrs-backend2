package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/storage")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
public class StorageController {
    @Autowired
    private StorageService storage;

    @GetMapping("/test")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> test() {
        System.out.println("=== STORAGE CONTROLLER TEST ENDPOINT CALLED ===");
        return ResponseEntity.ok("Storage controller is working!");
    }

    @PostMapping("/presign")
    @org.springframework.security.access.prepost.PreAuthorize("permitAll()")
    public ResponseEntity<Map<String, Object>> presign(@RequestBody Map<String, String> req) throws Exception {
        System.out.println("=== PRESIGN DEBUG ===");
        System.out.println("Request received: " + req);
        try {
            String caseId = req.get("caseId");
            String fileName = req.get("fileName");
            String contentType = req.getOrDefault("contentType", "application/octet-stream");
            
            System.out.println("Parameters: caseId=" + caseId + ", fileName=" + fileName + ", contentType=" + contentType);
            
            Map<String, Object> res = storage.presignPut(caseId, fileName, contentType, 900);
            System.out.println("Presign response: " + res);
            System.out.println("=== PRESIGN DEBUG END ===");
            return ResponseEntity.ok(res);
        } catch (Exception e) {
            System.out.println("=== PRESIGN ERROR ===");
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
            System.out.println("=== PRESIGN ERROR END ===");
            throw e;
        }
    }

    @GetMapping("/presign-get")
    @org.springframework.security.access.prepost.PreAuthorize("permitAll()")
    public ResponseEntity<java.util.Map<String, String>> presignGet(@RequestParam String objectKey) {
        String url = storage.presignedGet(objectKey, 300);
        return ResponseEntity.ok(java.util.Collections.singletonMap("url", url));
    }
}
