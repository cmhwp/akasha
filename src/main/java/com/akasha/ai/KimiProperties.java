package com.akasha.ai;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "akasha.ai.kimi")
public class KimiProperties {

    /**
     * OpenAI-compatible API base url.
     * Example: https://api.moonshot.cn/v1
     */
    private String baseUrl = "https://api.moonshot.cn/v1";

    /**
     * API key (DO NOT hardcode; set via env var).
     */
    private String apiKey;

    /**
     * Default model name.
     * Example: moonshot-v1-32k
     */
    private String model = "moonshot-v1-32k";
}

