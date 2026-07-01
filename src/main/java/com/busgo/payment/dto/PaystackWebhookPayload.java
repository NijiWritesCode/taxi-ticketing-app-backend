package com.busgo.payment.dto;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public record PaystackWebhookPayload(
    String id,
    String event,
    EventData data
) {
    public record EventData(
        String status,
        String reference,
        Long amount,
        String gateway_response,
        String channel,
        Map<String, Object> metadata
    ) {
        @JsonIgnore
        public Map<String, Object> asMap() {
            try {
                ObjectMapper mapper = new ObjectMapper();
                return mapper.convertValue(this, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                return Map.of();
            }
        }
    }
}
