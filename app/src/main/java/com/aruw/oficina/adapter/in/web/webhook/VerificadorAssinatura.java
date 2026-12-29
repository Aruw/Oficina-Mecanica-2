package com.aruw.oficina.adapter.in.web.webhook;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
@EnableConfigurationProperties(WebhookProperties.class)
public class VerificadorAssinatura {

    static final String PREFIXO = "sha256=";
    private static final String ALGORITMO = "HmacSHA256";

    private final byte[] segredo;

    public VerificadorAssinatura(WebhookProperties properties) {
        String valor = properties.segredo();
        this.segredo = valor == null ? new byte[0] : valor.getBytes(StandardCharsets.UTF_8);
    }

    public void validar(String corpo, String assinatura) {
        if (segredo.length == 0) {
            throw new AssinaturaInvalidaException("Webhook desabilitado: WEBHOOK_SECRET não configurado");
        }
        if (assinatura == null || !assinatura.startsWith(PREFIXO)) {
            throw new AssinaturaInvalidaException("Cabeçalho X-Assinatura ausente ou fora do formato sha256=<hex>");
        }
        byte[] esperada = assinar(corpo).getBytes(StandardCharsets.UTF_8);
        byte[] recebida = assinatura.substring(PREFIXO.length()).toLowerCase().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(esperada, recebida)) {
            throw new AssinaturaInvalidaException("Assinatura não confere com o corpo da notificação");
        }
    }

    String assinar(String corpo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(segredo, ALGORITMO));
            return HexFormat.of().formatHex(mac.doFinal(corpo.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 indisponível", e);
        }
    }
}
