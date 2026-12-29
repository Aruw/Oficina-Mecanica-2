package com.aruw.oficina.adapter.in.web.webhook;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.webhook")
public record WebhookProperties(String segredo) {
}
