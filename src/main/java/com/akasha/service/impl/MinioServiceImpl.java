package com.akasha.service.impl;

import com.akasha.common.exception.BusinessException;
import com.akasha.config.MinioConfig;
import com.akasha.service.MinioService;
import io.minio.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioServiceImpl implements MinioService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    @PostConstruct
    @Override
    public void initBucket() {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .build()
            );
            if (!exists) {
                minioClient.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(minioConfig.getBucketName())
                                .build()
                );
                log.info("Created MinIO bucket: {}", minioConfig.getBucketName());
            }
        } catch (Exception e) {
            log.error("Failed to initialize MinIO bucket", e);
        }
    }

    @Override
    public String uploadContent(String content, String key) {
        try {
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            ByteArrayInputStream stream = new ByteArrayInputStream(bytes);

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .stream(stream, bytes.length, -1)
                            .contentType("text/markdown; charset=utf-8")
                            .build()
            );

            return key;
        } catch (Exception e) {
            log.error("Failed to upload content to MinIO", e);
            throw new BusinessException("上传内容失败");
        }
    }

    @Override
    public String getContent(String key) {
        try {
            InputStream stream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .build()
            );
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("Failed to get content from MinIO: {}", key, e);
            throw new BusinessException("获取内容失败");
        }
    }

    @Override
    public String uploadFile(MultipartFile file, String prefix) {
        try {
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            String key = prefix + "/" + UUID.randomUUID() + extension;

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            return key;
        } catch (Exception e) {
            log.error("Failed to upload file to MinIO", e);
            throw new BusinessException("上传文件失败");
        }
    }

    @Override
    public InputStream downloadFile(String key) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .build()
            );
        } catch (Exception e) {
            log.error("Failed to download file from MinIO: {}", key, e);
            throw new BusinessException("下载文件失败");
        }
    }

    @Override
    public void deleteFile(String key) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .build()
            );
        } catch (Exception e) {
            log.error("Failed to delete file from MinIO: {}", key, e);
        }
    }

    @Override
    public String getFileUrl(String key) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(key)
                            .method(Method.GET)
                            .expiry(1, TimeUnit.HOURS)
                            .build()
            );
        } catch (Exception e) {
            log.error("Failed to generate file URL: {}", key, e);
            throw new BusinessException("生成文件链接失败");
        }
    }

    @Override
    public String getPublicFileUrl(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String endpoint = Objects.requireNonNullElse(minioConfig.getPublicEndpoint(), minioConfig.getEndpoint());
        if (endpoint == null || endpoint.isBlank()) {
            throw new BusinessException("MinIO endpoint 未配置");
        }
        String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        return base + "/" + minioConfig.getBucketName() + "/" + key;
    }
}
