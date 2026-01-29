package com.PCRS.pcrs1.controller;

import com.PCRS.pcrs1.dto.PcrsDTOs.DocumentDTO;
import com.PCRS.pcrs1.model.Document;
import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.service.DocumentService;
import com.PCRS.pcrs1.service.CaseService;
import com.PCRS.pcrs1.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/documents")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
public class DocumentController {

    private static final Logger logger = LoggerFactory.getLogger(DocumentController.class);

    @Autowired
    private DocumentService service;

    @Autowired
    private CaseService caseService;

    @Autowired
    private UserService userService;

    @Value("${server.port:8080}")
    private int serverPort;

    @Autowired
    private com.PCRS.pcrs1.service.StorageService storageService;
    @Value("${minio.bucket:pcrs-documents}")
    private String minioBucket;

    /**
     * POST: /api/documents/upload
     * This handles the Multipart file upload from your React frontend.
     */
    @PostMapping("/upload")
    @PreAuthorize("hasAnyRole('DESK_OFFICER', 'INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<DocumentDTO> uploadDocument(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "caseId", required = false) String caseIdParam,
            @RequestParam(value = "case_id", required = false) String caseIdParamAlt,
            @RequestParam(value = "caseNumber", required = false) String caseNumberParam,
            @RequestParam(value = "case_number", required = false) String caseNumberParamAlt,
            @RequestParam(value = "file_name", required = false) String fileNameUnderscore,
            @RequestParam(value = "fileName", required = false) String fileNameCamel,
            @RequestParam(value = "originalName", required = false) String originalNameParam,
            @RequestParam Map<String, String> params,
            HttpServletRequest request,
            Principal principal) {

        try {
            String rawCaseId = firstNonBlank(
                    caseIdParam,
                    caseIdParamAlt,
                    params.get("caseId"),
                    params.get("case_id")
            );
            String rawCaseNumber = firstNonBlank(
                    caseNumberParam,
                    caseNumberParamAlt,
                    params.get("caseNumber"),
                    params.get("case_number")
            );
            rawCaseId = firstCsvValue(rawCaseId);
            rawCaseNumber = firstCsvValue(rawCaseNumber);

            Integer caseNumber = null;
            if (rawCaseNumber != null && !rawCaseNumber.trim().isEmpty()) {
                try {
                    caseNumber = Integer.valueOf(rawCaseNumber.trim());
                } catch (NumberFormatException ignored) {
                }
            }

            Case caseEntity = null;
            if (rawCaseId != null && !rawCaseId.trim().isEmpty()) {
                String cleanId = firstCsvValue(rawCaseId).trim();
                caseEntity = caseService.getById(cleanId);
                
                // If not found, check if it's a Case Number format (e.g. C-123 or just 123)
                // First, try Native Lookup to bypass Hibernate cache issues (Ghost Records)
                if (caseEntity == null) {
                    caseEntity = caseService.getByIdNative(cleanId);
                }

                if (caseEntity == null) {
                    Integer extractedNum = null;
                    if (cleanId.matches("\\d+")) {
                        extractedNum = Integer.valueOf(cleanId);
                    } else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) {
                        extractedNum = Integer.valueOf(cleanId.substring(2));
                    } else if (cleanId.toUpperCase().startsWith("PCRS-") && cleanId.substring(5).matches("\\d+")) {
                        extractedNum = Integer.valueOf(cleanId.substring(5));
                    }
                    
                    if (extractedNum != null) {
                         caseEntity = caseService.getByCaseNumber(extractedNum);
                    }
                }

                // Retry if not found immediately (Race condition fix)
                if (caseEntity == null) {
                    try {
                        Thread.sleep(500);
                        caseEntity = caseService.getById(cleanId); // Retry UUID
                        if (caseEntity == null) {
                             // Retry number lookup if applicable
                             Integer extractedNum = null;
                             if (cleanId.matches("\\d+")) extractedNum = Integer.valueOf(cleanId);
                             else if (cleanId.toUpperCase().startsWith("C-") && cleanId.substring(2).matches("\\d+")) extractedNum = Integer.valueOf(cleanId.substring(2));
                             
                             if (extractedNum != null) caseEntity = caseService.getByCaseNumber(extractedNum);
                        }
                    } catch (InterruptedException e) {}
                }
            }
            if (caseEntity == null && caseNumber != null) {
                caseEntity = caseService.getByCaseNumber(caseNumber);
                // Retry if not found immediately
                if (caseEntity == null) {
                    try {
                        Thread.sleep(500);
                        caseEntity = caseService.getByCaseNumber(caseNumber);
                    } catch (InterruptedException e) {}
                }
            }
            if (caseEntity == null) {
                User currentUser = null;
                
                // 1. Try to find user by Token ID (Preferred)
                if (principal instanceof JwtAuthenticationToken jwtAuth) {
                    String userId = jwtAuth.getToken().getSubject();
                    // Use NATIVE check to bypass cache
                    if (userService.existsByIdNative(userId)) {
                        currentUser = userService.getById(userId);
                    }
                }

                // 2. Fallback to Username
                if (currentUser == null && principal != null) {
                    String username = principal.getName();
                    // Use NATIVE lookup to ensure we get the correct DB user
                    currentUser = userService.getByUsernameNative(username);
                }

                if (currentUser != null) {
                    caseEntity = caseService.getLatestForUser(currentUser);
                    if (caseEntity != null) {
                         logger.info("Found latest case {} for user {}", caseEntity.getCaseId(), currentUser.getUsername());
                    } else {
                         logger.warn("No latest case found for user {}", currentUser.getUsername());
                    }
                } else {
                    logger.warn("User not found for upload fallback. Principal: {}", principal != null ? principal.getName() : "null");
                }
            }
            if (caseEntity == null) {
                logger.error("Upload failed: Case not found. Params: caseId={}, caseNumber={}, User={}", 
                        rawCaseId, rawCaseNumber, (principal != null ? principal.getName() : "null"));
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Case not found for upload");
            }

            // Flexible mapping for metadata
            String type = params.getOrDefault("typeOfDocument", params.getOrDefault("type", "General Document"));
            String storage = params.getOrDefault("locationOfTheStorage", "Registry Storage");

            String digitalPath;
            String viewUrl;
            String originalName;
            String objectName;
            if (file == null || file.isEmpty()) {
                originalName = firstNonBlank(
                        fileNameUnderscore,
                        fileNameCamel,
                        originalNameParam,
                        params.get("file_name"),
                        params.get("fileName"),
                        params.get("originalName")
                );
                if ((originalName == null || originalName.trim().isEmpty()) && request != null) {
                    try {
                        int length = request.getContentLength();
                        if (length >= 0 && length <= 1024 * 1024) {
                            byte[] body = request.getInputStream().readAllBytes();
                            originalName = firstNonBlank(
                                    extractMultipartField(body, "file_name"),
                                    extractMultipartField(body, "fileName"),
                                    extractMultipartField(body, "originalName")
                            );
                        }
                    } catch (Exception ignored) {
                    }
                }
                if (originalName == null || originalName.trim().isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is missing");
                }
                originalName = sanitizeFilename(originalName);
                objectName = "cases/" + caseEntity.getCaseId() + "/" + originalName;
                try {
                    if (!storageService.exists(objectName)) {
                        throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "File not found in MinIO for metadata-only upload");
                    }
                    digitalPath = "minio://" + minioBucket + "/" + objectName;
                    viewUrl = storageService.presignedGet(objectName, 3600);
                } catch (ResponseStatusException ex) {
                    throw ex;
                } catch (Exception ex) {
                    logger.error("MinIO presign failed for metadata-only upload: {}", ex.getMessage(), ex);
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MinIO not available");
                }
            } else {
                originalName = sanitizeFilename(file.getOriginalFilename());
                objectName = "cases/" + caseEntity.getCaseId() + "/" + originalName;
                String contentType = file.getContentType();
                try {
                    storageService.upload(objectName, file, contentType);
                    digitalPath = "minio://" + minioBucket + "/" + objectName;
                    viewUrl = storageService.presignedGet(objectName, 3600);
                } catch (Exception ex) {
                    logger.error("MinIO upload failed: {}", ex.getMessage(), ex);
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MinIO upload failed");
                }
            }

            Document document = new Document();
            document.setDocumentId("DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            document.setCaseEntity(caseEntity);
            document.setTypeOfDocument(type);
            document.setFileName(originalName);
            document.setDate(LocalDate.now());
            document.setDigitalFilePath(digitalPath);
            document.setLocationOfTheStorage(storage);
            document.setDocumentUpload(viewUrl);
            document.setViewTheUploadedDocument(viewUrl);

            Document saved = service.save(document);
            logger.info("=== DOCUMENT SAVE DEBUG ===");
            logger.info("Saved document ID: {}", saved.getDocumentId());
            logger.info("Saved document case ID: {}", saved.getCaseEntity() != null ? saved.getCaseEntity().getCaseId() : "NULL");
            logger.info("Document file name: {}", saved.getFileName());
            logger.info("Document digital path: {}", saved.getDigitalFilePath());
            logger.info("=== DOCUMENT SAVE DEBUG END ===");

            return ResponseEntity.status(HttpStatus.CREATED).body(convertToDTO(saved));

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Upload failed: ", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Upload error: " + e.getMessage());
        }
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v;
            }
        }
        return null;
    }

    private static String extractMultipartField(byte[] body, String fieldName) {
        if (body == null || body.length == 0 || fieldName == null || fieldName.isBlank()) {
            return null;
        }
        String text = new String(body, java.nio.charset.StandardCharsets.ISO_8859_1);
        String marker = "name=\"" + fieldName + "\"";
        int idx = text.indexOf(marker);
        if (idx < 0) return null;
        int headerEnd = text.indexOf("\r\n\r\n", idx);
        int headerEndLen = 4;
        if (headerEnd < 0) {
            headerEnd = text.indexOf("\n\n", idx);
            headerEndLen = 2;
        }
        if (headerEnd < 0) return null;
        int valueStart = headerEnd + headerEndLen;
        int valueEnd = text.indexOf("\r\n--", valueStart);
        if (valueEnd < 0) {
            valueEnd = text.indexOf("\n--", valueStart);
        }
        if (valueEnd < 0) {
            valueEnd = text.length();
        }
        String value = text.substring(valueStart, valueEnd).trim();
        return value.isEmpty() ? null : value;
    }

    private static String firstCsvValue(String value) {
        if (value == null) return null;
        String v = value.trim();
        if (v.isEmpty()) return null;
        int comma = v.indexOf(',');
        if (comma >= 0) {
            String first = v.substring(0, comma).trim();
            return first.isEmpty() ? null : first;
        }
        return v;
    }

    private static String sanitizeFilename(String filename) {
        if (filename == null) {
            return "file";
        }
        String name = filename.trim();
        if (name.isEmpty()) {
            return "file";
        }
        name = name.replace('\u0000', '_');
        name = name.replace("\\", "/");
        int slash = name.lastIndexOf('/');
        if (slash >= 0 && slash < name.length() - 1) {
            name = name.substring(slash + 1);
        } else if (slash >= 0) {
            name = "file";
        }
        name = name.replace("..", ".");
        name = name.replace(":", "_");
        name = name.replace("|", "_");
        name = name.replace("<", "_");
        name = name.replace(">", "_");
        name = name.replace("\"", "_");
        name = name.trim();
        if (name.isEmpty()) {
            return "file";
        }
        if (name.length() > 180) {
            name = name.substring(name.length() - 180);
        }
        return name;
    }

    @GetMapping("/test")
    public ResponseEntity<String> test() {
        System.out.println("=== TEST ENDPOINT CALLED ===");
        return ResponseEntity.ok("Backend test endpoint working!");
    }

    @GetMapping("/debug")
    @PreAuthorize("permitAll()")
    public ResponseEntity<String> debug() {
        System.out.println("=== DEBUG ENDPOINT CALLED ===");
        return ResponseEntity.ok("Backend is alive and receiving requests!");
    }

    @GetMapping("/view/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<Resource> viewDocument(@PathVariable String id) {
        try {
            Document document = resolveDocument(id);
            if (document == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
            }
            String pathString = document.getDigitalFilePath();
            if (pathString == null || pathString.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File path not stored for document");
            }

            if (pathString.startsWith("minio://")) {
                String objectName = extractObjectName(pathString);
                byte[] data = storageService.get(objectName);
                ByteArrayResource resource = new ByteArrayResource(data);
                String filename = document.getFileName() != null ? document.getFileName() : "document";
                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                        .body(resource);
            }

            Path baseUploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "documents");
            Path path = Paths.get(pathString);
            if (!path.isAbsolute()) {
                if (pathString.contains("uploads") || pathString.contains("documents")) {
                    path = Paths.get(System.getProperty("user.dir")).resolve(pathString).normalize();
                } else {
                    if (!Files.exists(baseUploadDir)) {
                        Files.createDirectories(baseUploadDir);
                    }
                    path = baseUploadDir.resolve(pathString).normalize();
                }
            }
            if (!Files.exists(path)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found on server");
            }

            byte[] data = Files.readAllBytes(path);
            ByteArrayResource resource = new ByteArrayResource(data);

            String filename = document.getFileName() != null ? document.getFileName() : "document";
            String mime = Files.probeContentType(path);
            MediaType mediaType = (mime != null) ? MediaType.parseMediaType(mime) : MediaType.APPLICATION_OCTET_STREAM;

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error reading file: " + e.getMessage());
        }
    }

    @GetMapping("/download/{id}")
    @PreAuthorize("permitAll()")
    public ResponseEntity<Resource> downloadDocument(@PathVariable String id) {
        try {
            Document document = resolveDocument(id);
            if (document == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
            }
            String pathString = document.getDigitalFilePath();
            if (pathString == null || pathString.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File path not stored for document");
            }

            if (pathString.startsWith("minio://")) {
                String objectName = extractObjectName(pathString);
                byte[] data = storageService.get(objectName);
                ByteArrayResource resource = new ByteArrayResource(data);
                String filename = document.getFileName() != null ? document.getFileName() : "document";
                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                        .body(resource);
            }

            Path baseUploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "documents");
            Path path = Paths.get(pathString);
            if (!path.isAbsolute()) {
                if (pathString.contains("uploads") || pathString.contains("documents")) {
                    path = Paths.get(System.getProperty("user.dir")).resolve(pathString).normalize();
                } else {
                    if (!Files.exists(baseUploadDir)) {
                        Files.createDirectories(baseUploadDir);
                    }
                    path = baseUploadDir.resolve(pathString).normalize();
                }
            }
            if (!Files.exists(path)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found on server");
            }

            byte[] data = Files.readAllBytes(path);
            ByteArrayResource resource = new ByteArrayResource(data);

            String filename = document.getFileName() != null ? document.getFileName() : "document";
            String mime = Files.probeContentType(path);
            MediaType mediaType = (mime != null) ? MediaType.parseMediaType(mime) : MediaType.APPLICATION_OCTET_STREAM;

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error reading file: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/view")
    @PreAuthorize("permitAll()")
    public ResponseEntity<Resource> viewDocumentAlt(@PathVariable String id) {
        return viewDocument(id);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("permitAll()")
    public ResponseEntity<Resource> downloadDocumentAlt(@PathVariable String id) {
        return downloadDocument(id);
    }

    @PostMapping
    @CrossOrigin(origins = "http://localhost:3000")
    @PreAuthorize("hasAnyRole('DESK_OFFICER', 'INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<com.PCRS.pcrs1.dto.PcrsDTOs.DocumentDTO> createDocument(@RequestBody java.util.Map<String, Object> body) {
        System.out.println("=== DOCUMENT CREATION DEBUG ===");
        System.out.println("Request body received: " + body);
        System.out.println("=== DOCUMENT CREATION DEBUG END ===");
        
        String caseId = String.valueOf(body.get("caseId"));
        String objectKey = String.valueOf(body.get("objectKey"));
        String typeOfDocument = String.valueOf(body.getOrDefault("typeOfDocument", "General Document"));
        String location = String.valueOf(body.getOrDefault("locationOfTheStorage", "MinIO - pcrs-file"));
        String originalName = String.valueOf(body.getOrDefault("originalName", ""));
        java.time.LocalDate date = java.time.LocalDate.now();
        Case c = caseService.getById(caseId);
        if (c == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Case not found");
        Document d = new Document();
        d.setDocumentId("DOC-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        d.setCaseEntity(c);
        d.setTypeOfDocument(typeOfDocument);
        d.setFileName(originalName);
        d.setDate(date);
        d.setDigitalFilePath(objectKey);
        d.setLocationOfTheStorage(location);
        Document saved = service.save(d);
        return ResponseEntity.status(HttpStatus.CREATED).body(convertToDTO(saved));
    }

    private String extractObjectName(String minioPath) {
        // minio://bucket/objectName...
        String withoutScheme = minioPath.substring("minio://".length());
        int firstSlash = withoutScheme.indexOf('/');
        if (firstSlash <= 0) return withoutScheme;
        String bucketInPath = withoutScheme.substring(0, firstSlash);
        String objectName = withoutScheme.substring(firstSlash + 1);
        return objectName;
    }

    /**
     * PUT: /api/documents/{id}
     * Re-added to handle metadata updates.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DESK_OFFICER', 'INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<DocumentDTO> update(@PathVariable String id, @RequestBody DocumentDTO dto) {
        Document existing = service.getById(id);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        }

        existing.setTypeOfDocument(dto.getTypeOfDocument());
        existing.setFileName(dto.getFileName());
        existing.setDigitalFilePath(dto.getDigitalFilePath());
        existing.setLocationOfTheStorage(dto.getLocationOfTheStorage());

        if (dto.getCaseId() != null) {
            Case c = caseService.getById(dto.getCaseId());
            if (c != null) existing.setCaseEntity(c);
        }

        Document updated = service.save(existing);
        return ResponseEntity.ok(convertToDTO(updated));
    }

    @GetMapping("/case/{caseId}")
    public ResponseEntity<List<DocumentDTO>> listByCaseId(@PathVariable String caseId) {
        String resolvedCaseId = caseId;
        
        // Attempt to resolve C-XXX or numeric ID to UUID
        Case caseEntity = null;
        
        // 1. Try UUID lookup
        caseEntity = caseService.getById(caseId);
        
        // 2. Try Native lookup (Ghost Record)
        if (caseEntity == null) {
            caseEntity = caseService.getByIdNative(caseId);
        }
        
        // 3. Try Case Number parsing
        if (caseEntity == null) {
            Integer extractedNum = null;
            if (caseId.matches("\\d+")) {
                extractedNum = Integer.valueOf(caseId);
            } else if (caseId.toUpperCase().startsWith("C-") && caseId.substring(2).matches("\\d+")) {
                extractedNum = Integer.valueOf(caseId.substring(2));
            } else if (caseId.toUpperCase().startsWith("PCRS-") && caseId.substring(5).matches("\\d+")) {
                extractedNum = Integer.valueOf(caseId.substring(5));
            }
            
            if (extractedNum != null) {
                caseEntity = caseService.getByCaseNumber(extractedNum);
            }
        }
        
        if (caseEntity != null) {
            resolvedCaseId = caseEntity.getCaseId();
        }
        
        return ResponseEntity.ok(service.listByCaseId(resolvedCaseId).stream()
                .map(this::convertToDTO).collect(Collectors.toList()));
    }

    @GetMapping
    public ResponseEntity<List<DocumentDTO>> listAll() {
        return ResponseEntity.ok(service.listAll().stream()
                .map(this::convertToDTO).collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(convertToDTO(service.getById(id)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('DESK_OFFICER', 'INVESTIGATOR', 'ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private DocumentDTO convertToDTO(Document document) {
        DocumentDTO dto = new DocumentDTO();
        dto.setDocumentId(document.getDocumentId());
        if (document.getCaseEntity() != null) {
            dto.setCaseId(document.getCaseEntity().getCaseId());
        }
        dto.setTypeOfDocument(document.getTypeOfDocument());
        dto.setFileName(document.getFileName());
        String viewUrl;
        String path = document.getDigitalFilePath();
        if (path != null && !path.isEmpty() && !path.contains(":") && !path.startsWith("/")) {
            try {
                viewUrl = storageService.presignedGet(path, 300);
            } catch (Exception e) {
                viewUrl = "http://localhost:" + serverPort + "/api/documents/view/" + document.getDocumentId();
            }
        } else if (path != null && path.startsWith("minio://")) {
            String objectName = extractObjectName(path);
            try {
                viewUrl = storageService.presignedGet(objectName, 300);
            } catch (Exception e) {
                viewUrl = "http://localhost:" + serverPort + "/api/documents/view/" + document.getDocumentId();
            }
        } else {
            viewUrl = "http://localhost:" + serverPort + "/api/documents/view/" + document.getDocumentId();
        }
        dto.setDocumentUpload(viewUrl);
        dto.setDigitalFilePath(document.getDigitalFilePath());
        dto.setDate(document.getDate());
        dto.setLocationOfTheStorage(document.getLocationOfTheStorage());
        dto.setViewTheUploadedDocument(viewUrl);
        return dto;
    }

    private Document resolveDocument(String identifier) {
        Document document = service.getById(identifier);
        if (document != null) {
            return document;
        }
        document = service.getByDigitalFilePath(identifier);
        if (document != null) {
        return document;
        }
        document = service.getByFileName(identifier);
        if (document != null) {
            return document;
        }
        document = service.getLatestForCase(identifier);
        if (document != null) {
            return document;
        }
        List<Document> all = service.listAll();
        if (all != null) {
            for (Document d : all) {
                if (identifier != null && identifier.equals(d.getDocumentId())) {
                    return d;
                }
            }
        }
        return null;
    }
}
