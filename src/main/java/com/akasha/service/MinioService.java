package com.akasha.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface MinioService {

    void initBucket();

    String uploadContent(String content, String key);

    String getContent(String key);

    String uploadFile(MultipartFile file, String prefix);

    InputStream downloadFile(String key);

    void deleteFile(String key);

    String getFileUrl(String key);

    String getPublicFileUrl(String key);
}
