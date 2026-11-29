package com.intrumentoev.demo.service.service.auth;

public interface TotpService {

    /**
     * Genera una clave secreta aleatoria Base32 de 160 bits (32 caracteres) para enrolamiento TOTP.
     */
    String generateSecretKey();

    /**
     * Genera la URI estándar otpauth:// para escaneo o vinculación con Google Authenticator.
     */
    String generateTotpUri(String email, String secretKey);

    /**
     * Genera una imagen QR en formato Data URL (data:image/png;base64,...) lista para renderizar en clientes móviles y web.
     */
    String generateQrCodeDataUrl(String otpauthUri);

    /**
     * Valida si un código numérico de 6 dígitos coincide con la clave secreta en la ventana de tiempo actual (+/- 30s).
     */
    boolean verifyCode(String secretKey, String code);

    /**
     * Genera el código actual correspondiente al segundo en curso (útil para pruebas y sincronización).
     */
    String generateCurrentCode(String secretKey);
}
