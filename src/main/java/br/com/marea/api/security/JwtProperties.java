package br.com.marea.api.security;

import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;

/**
 * Propriedades de configuração do JWT.
 */
@Getter
@Setter
@NoArgsConstructor
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    private static final int TAMANHO_MINIMO_SEGREDO = 32;

    @NotBlank
    private String secret;

    @Min(1)
    private long expirationMs;

    @NotBlank
    private String issuer;

    @PostConstruct
    void validar() {
        if (secret == null
                || secret.getBytes(StandardCharsets.UTF_8).length < TAMANHO_MINIMO_SEGREDO) {
            throw new IllegalStateException(
                    "app.jwt.secret deve ter pelo menos 32 bytes");
        }
    }
}
