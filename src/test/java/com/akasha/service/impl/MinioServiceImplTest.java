package com.akasha.service.impl;

import com.akasha.config.MinioConfig;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class MinioServiceImplTest {

    @Test
    void shouldBuildPublicUrlUsingPublicEndpointWhenProvided() {
        MinioConfig config = new MinioConfig();
        config.setEndpoint("http://internal:9000");
        config.setPublicEndpoint("https://cdn.example.com/");
        config.setBucketName("akasha");

        MinioServiceImpl service = new MinioServiceImpl(mock(MinioClient.class), config);
        assertThat(service.getPublicFileUrl("avatars/1/a.png"))
                .isEqualTo("https://cdn.example.com/akasha/avatars/1/a.png");
    }

    @Test
    void shouldBuildPublicUrlUsingEndpointWhenPublicEndpointNotProvided() {
        MinioConfig config = new MinioConfig();
        config.setEndpoint("http://localhost:9000/");
        config.setBucketName("akasha");

        MinioServiceImpl service = new MinioServiceImpl(mock(MinioClient.class), config);
        assertThat(service.getPublicFileUrl("avatars/1/a.png"))
                .isEqualTo("http://localhost:9000/akasha/avatars/1/a.png");
    }
}

