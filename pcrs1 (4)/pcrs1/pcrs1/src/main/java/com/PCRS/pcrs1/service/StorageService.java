package com.PCRS.pcrs1.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    String upload(String objectName, MultipartFile file, String contentType);
    byte[] get(String objectName);
    String presignedGet(String objectName, Integer expirySeconds);
    boolean exists(String objectName);
    java.util.Map<String, Object> presignPut(String caseId, String fileName, String contentType, int expirySeconds) throws Exception;
}
