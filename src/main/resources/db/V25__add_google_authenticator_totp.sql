-- Soporte de Google Authenticator (TOTP RFC 6238) para autenticación en dos pasos
ALTER TABLE auth
    ADD COLUMN IF NOT EXISTS totp_secret VARCHAR(128),
    ADD COLUMN IF NOT EXISTS totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS totp_enabled_at TIMESTAMPTZ;
