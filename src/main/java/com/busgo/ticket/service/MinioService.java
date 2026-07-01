package com.busgo.ticket.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioClient minioClient;

    @Value("${busgo.minio.bucket:busgo-tickets}")
    private String bucketName;
    
    @Value("${busgo.minio.endpoint:http://localhost:9000}")
    private String endpoint;

    public String upload(String filename, byte[] data, String contentType) {
        try {
            String objectName = "qrcodes/" + filename;
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(new ByteArrayInputStream(data), data.length, -1)
                    .contentType(contentType)
                    .build()
            );
            return endpoint + "/" + bucketName + "/" + objectName;
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload QR code to Minio", e);
        }
    }
}
