package com.akasha.ai;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
@RequiredArgsConstructor
public class KimiChatClient {

    private final KimiProperties props;

    public String chat(List<ChatMessage> messages, double temperature, Integer maxTokens) {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "未配置 KIMI_API_KEY");
        }
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "messages不能为空");
        }

        RestClient client = RestClient.builder()
                .baseUrl(props.getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey().trim())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        ChatCompletionRequest req = new ChatCompletionRequest();
        req.setModel(props.getModel());
        req.setMessages(messages);
        req.setTemperature(temperature);
        req.setStream(false);
        if (maxTokens != null && maxTokens > 0) {
            req.setMaxTokens(maxTokens);
        }

        ChatCompletionResponse res = client.post()
                .uri("/chat/completions")
                .body(req)
                .retrieve()
                .body(ChatCompletionResponse.class);

        if (res == null || res.getChoices() == null || res.getChoices().isEmpty()) {
            throw new BusinessException(ResultCode.AI_EMPTY, "AI 返回为空");
        }
        Choice c0 = res.getChoices().get(0);
        if (c0 == null || c0.getMessage() == null || c0.getMessage().getContent() == null) {
            throw new BusinessException(ResultCode.AI_FORMAT_ERROR, "AI 返回格式异常");
        }
        return c0.getMessage().getContent();
    }

    @Data
    public static class ChatMessage {
        private String role;
        private String content;

        public static ChatMessage system(String content) {
            ChatMessage m = new ChatMessage();
            m.setRole("system");
            m.setContent(content);
            return m;
        }

        public static ChatMessage user(String content) {
            ChatMessage m = new ChatMessage();
            m.setRole("user");
            m.setContent(content);
            return m;
        }
    }

    @Data
    public static class ChatCompletionRequest {
        private String model;
        private List<ChatMessage> messages;
        private Double temperature;
        @JsonProperty("max_tokens")
        private Integer maxTokens;
        private Boolean stream;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ChatCompletionResponse {
        private List<Choice> choices;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {
        private ChatMessage message;
    }
}

