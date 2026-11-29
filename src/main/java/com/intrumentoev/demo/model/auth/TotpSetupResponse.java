package com.intrumentoev.demo.model.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TotpSetupResponse {
    private String secret;
    private String otpauthUri;
    private String qrCodeDataUrl;
    @Builder.Default
    private Integer digits = 6;
    @Builder.Default
    private Integer period = 30;
    private String message;
}
