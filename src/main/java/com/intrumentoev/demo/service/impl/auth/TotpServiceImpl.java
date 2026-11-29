package com.intrumentoev.demo.service.impl.auth;

import com.intrumentoev.demo.service.service.auth.TotpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

@Service
@Slf4j
public class TotpServiceImpl implements TotpService {

    private static final String BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRET_BYTES_LEN = 20; // 160 bits -> 32 caracteres Base32
    private static final int TIME_STEP_SECONDS = 30;
    private static final int DIGITS = 6;
    private static final int MODULO = 1_000_000;
    private static final String ISSUER = "Banco Digital";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String generateSecretKey() {
        byte[] bytes = new byte[SECRET_BYTES_LEN];
        RANDOM.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    @Override
    public String generateTotpUri(String email, String secretKey) {
        String cleanEmail = email != null ? email.trim() : "usuario";
        String encodedIssuer = URLEncoder.encode(ISSUER, StandardCharsets.UTF_8).replace("+", "%20");
        String encodedLabel = encodedIssuer + ":" + URLEncoder.encode(cleanEmail, StandardCharsets.UTF_8).replace("+", "%20");
        return String.format(
                "otpauth://totp/%s?secret=%s&issuer=%s&algorithm=SHA1&digits=%d&period=%d",
                encodedLabel,
                secretKey.trim().toUpperCase(),
                encodedIssuer,
                DIGITS,
                TIME_STEP_SECONDS
        );
    }

    @Override
    public String generateQrCodeDataUrl(String otpauthUri) {
        if (otpauthUri == null || otpauthUri.isBlank()) {
            return null;
        }
        try {
            com.google.zxing.qrcode.QRCodeWriter qrCodeWriter = new com.google.zxing.qrcode.QRCodeWriter();
            com.google.zxing.common.BitMatrix bitMatrix = qrCodeWriter.encode(
                    otpauthUri,
                    com.google.zxing.BarcodeFormat.QR_CODE,
                    250,
                    250
            );
            java.io.ByteArrayOutputStream pngOutputStream = new java.io.ByteArrayOutputStream();
            com.google.zxing.client.j2se.MatrixToImageWriter.writeToStream(bitMatrix, "PNG", pngOutputStream);
            byte[] pngData = pngOutputStream.toByteArray();
            return "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(pngData);
        } catch (Exception e) {
            log.error("Error al generar código QR para URI TOTP: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public boolean verifyCode(String secretKey, String code) {
        if (secretKey == null || secretKey.isBlank() || code == null) {
            return false;
        }
        String cleanCode = code.trim().replaceAll("\\s+", "");
        if (!cleanCode.matches("^[0-9]{6}$")) {
            return false;
        }

        byte[] keyBytes;
        try {
            keyBytes = decodeBase32(secretKey);
        } catch (IllegalArgumentException e) {
            log.warn("Error decodificando clave secreta TOTP: {}", e.getMessage());
            return false;
        }

        long currentStep = (System.currentTimeMillis() / 1000L) / TIME_STEP_SECONDS;
        // Ventana de tolerancia: -1 paso, paso actual, +1 paso (+/- 30 segundos)
        for (int offset = -1; offset <= 1; offset++) {
            String expected = generateCodeForStep(keyBytes, currentStep + offset);
            if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), cleanCode.getBytes(StandardCharsets.UTF_8))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String generateCurrentCode(String secretKey) {
        byte[] keyBytes = decodeBase32(secretKey);
        long currentStep = (System.currentTimeMillis() / 1000L) / TIME_STEP_SECONDS;
        return generateCodeForStep(keyBytes, currentStep);
    }

    private String generateCodeForStep(byte[] key, long step) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(step).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);

            int offset = hash[hash.length - 1] & 0x0F;
            long binary =
                    ((hash[offset] & 0x7F) << 24) |
                    ((hash[offset + 1] & 0xFF) << 16) |
                    ((hash[offset + 2] & 0xFF) << 8) |
                    (hash[offset + 3] & 0xFF);

            long otp = binary % MODULO;
            return String.format("%06d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Error calculando código HMAC-SHA1 para TOTP", e);
        }
    }

    private static String encodeBase32(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                int index = (buffer >> bitsLeft) & 0x1F;
                sb.append(BASE32_CHARS.charAt(index));
            }
        }
        if (bitsLeft > 0) {
            buffer <<= (5 - bitsLeft);
            int index = buffer & 0x1F;
            sb.append(BASE32_CHARS.charAt(index));
        }
        return sb.toString();
    }

    private static byte[] decodeBase32(String base32) {
        String clean = base32.toUpperCase().replaceAll("[^A-Z2-7]", "");
        byte[] result = new byte[clean.length() * 5 / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int count = 0;
        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            int val = BASE32_CHARS.indexOf(c);
            if (val < 0) {
                throw new IllegalArgumentException("Carácter inválido en Base32: " + c);
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                result[count++] = (byte) ((buffer >> bitsLeft) & 0xFF);
            }
        }
        return Arrays.copyOf(result, count);
    }
}
