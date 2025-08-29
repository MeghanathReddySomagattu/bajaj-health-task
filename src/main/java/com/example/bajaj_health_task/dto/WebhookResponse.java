package com.example.bajaj_health_task.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data

public class WebhookResponse {
    @JsonProperty("webhook")
    private String webhookURL;

    private String accessToken;
}