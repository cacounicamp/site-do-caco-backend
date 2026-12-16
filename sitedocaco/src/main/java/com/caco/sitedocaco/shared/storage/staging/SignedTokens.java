package com.caco.sitedocaco.shared.storage.staging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Tokens curtos e assinados para URLs que o navegador abre sem o cabeçalho {@code Authorization}
 * (um {@code <img>} ou {@code <video>} de prévia, por exemplo). Cada token vale para uma finalidade, um valor e um prazo.
 */
@Component
public class SignedTokens {

    private static final String ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec key;

    public SignedTokens(@Value("${jwt.secret}") String secret) {
        // Chave derivada: um token daqui nunca se confunde com algo assinado diretamente com o segredo do JWT.
        this.key = new SecretKeySpec(hmac(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM),
                "sitedocaco:signed-urls"), ALGORITHM);
    }

    public String create(String purpose, String value, Duration validFor) {
        String payload = purpose + "\n" + Instant.now().plus(validFor).getEpochSecond() + "\n" + value;
        return ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + ENCODER.encodeToString(hmac(key, payload));
    }

    /** O valor assinado, ou vazio se o token é inválido, de outra finalidade ou já venceu. */
    public Optional<String> verify(String purpose, String token) {
        try {
            int dot = token.indexOf('.');
            String payload = new String(DECODER.decode(token.substring(0, dot)), StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(hmac(key, payload), DECODER.decode(token.substring(dot + 1)))) {
                return Optional.empty();
            }
            String[] parts = payload.split("\n", 3);
            if (!parts[0].equals(purpose) || Instant.now().getEpochSecond() > Long.parseLong(parts[1])) {
                return Optional.empty();
            }
            return Optional.of(parts[2]);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static byte[] hmac(SecretKeySpec key, String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
