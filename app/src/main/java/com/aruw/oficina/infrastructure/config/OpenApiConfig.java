package com.aruw.oficina.infrastructure.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Oficina Mecânica — API",
        version = "2.0.0",
        description = """
                Sistema Integrado de Atendimento e Execução de Serviços — Fase 2 (Arquitetura Hexagonal, K8s, IaC).

                1. Obtenha um token em **POST /api/auth/login**;
                2. Clique em **Authorize** e informe o token;
                3. As rotas **/api/public/** são usadas pelo cliente para acompanhar e aprovar a OS (sem token, com CPF/CNPJ);
                4. **/api/webhooks/orcamentos** recebe aprovações/recusas de sistemas externos, assinadas com HMAC-SHA256.
                """))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

}