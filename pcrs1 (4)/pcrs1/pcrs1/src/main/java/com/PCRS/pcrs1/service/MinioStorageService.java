package com.PCRS.pcrs1.service;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;

@Service
public class MinioStorageService implements StorageService {

    private final MinioClient client;
    private final String bucket;
    private final String endpointUrl;
    private volatile boolean bucketChecked = false;

    public MinioStorageService(
            @Value("${minio.endpoint}") String endpoint,
            @Value("${minio.accessKey}") String accessKey,
            @Value("${minio.secretKey}") String secretKey,
            @Value("${minio.bucket}") String bucket
    ) {
        this.client = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        this.bucket = bucket;
        this.endpointUrl = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            bucketChecked = true;
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    @Override
    public String upload(String objectName, MultipartFile file, String contentType) {
        try {
            if (!bucketChecked) {
                try {
                    boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
                    if (!exists) {
                        client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                    }
                    bucketChecked = true;
                } catch (Exception e) {
                    // Propagate on upload, but do not block application startup
                    throw new RuntimeException("MinIO bucket check/create failed: " + e.getMessage(), e);
                }
            }
            PutObjectArgs args = PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(contentType != null ? contentType : "application/octet-stream")
                    .build();
            client.putObject(args);
            return objectName;
        } catch (Exception e) {
            throw new RuntimeException("MinIO upload failed: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] get(String objectName) {
        try {
            var stream = client.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
            byte[] data = stream.readAllBytes();
            stream.close();
            return data;
        } catch (Exception e) {
            throw new RuntimeException("MinIO get failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String presignedGet(String objectName, Integer expirySeconds) {
        try {
            return client.getPresignedObjectUrl(
                    io.minio.GetPresignedObjectUrlArgs.builder()
                            .method(io.minio.http.Method.GET)
                            .bucket(bucket)
                            .object(objectName)
                            .expiry(expirySeconds != null ? expirySeconds : 300)
                            .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("MinIO presign failed: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean exists(String objectName) {
        try {
            client.statObject(StatObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
            return true;
        } catch (ErrorResponseException e) {
            String code = e.errorResponse() != null ? e.errorResponse().code() : null;
            if ("NoSuchKey".equalsIgnoreCase(code) || "NoSuchObject".equalsIgnoreCase(code)) {
                return false;
            }
            throw new RuntimeException("MinIO stat failed: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new RuntimeException("MinIO stat failed: " + e.getMessage(), e);
        }
    }

    @Override
    public java.util.Map<String, Object> presignPut(String caseId, String fileName, String contentType, int expirySeconds) throws Exception {
        String objectKey = "cases/" + caseId + "/" + java.util.UUID.randomUUID() + "-" + fileName;
        java.util.Map<String, String> headers = new java.util.HashMap<>();
        headers.put("Content-Type", contentType != null ? contentType : "application/octet-stream");
        String url = client.getPresignedObjectUrl(
                io.minio.GetPresignedObjectUrlArgs.builder()
                        .method(io.minio.http.Method.PUT)
                        .bucket(bucket)
                        .object(objectKey)
                        .expiry(expirySeconds)
                        .extraHeaders(headers)
                        .build()
        );
        java.util.Map<String, Object> out = new java.util.HashMap<>();
        out.put("url", url);
        out.put("key", objectKey);
        out.put("bucket", bucket);
        out.put("expires", expirySeconds);
        return out;
    }
}
