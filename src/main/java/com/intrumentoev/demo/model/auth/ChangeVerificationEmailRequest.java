package com.intrumentoev.demo.model.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangeVerificationEmailRequest {

    @NotBlank(message = "El challengeId es obligatorio")
    private String challengeId;

    @NotBlank(message = "El pollToken es obligatorio")
    private String pollToken;

    @NotBlank(message = "El nuevo correo electrónico es obligatorio")
    @Email(message = "El formato del nuevo correo electrónico no es válido")
    private String nuevoEmail;
}
