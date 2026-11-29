package br.com.lojapix.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
    @Schema(example = "1") @NotNull @Positive Long productId,
    @Schema(example = "Pessoa de Teste")
    @NotBlank @Size(max = 120) @Pattern(regexp = "[^\\p{Cntrl}]+") String payerName,
    @Schema(example = "cliente@example.test")
    @NotBlank @Email @Size(max = 254) @Pattern(regexp = "[^\\p{Cntrl}]+") String payerEmail,
    @Schema(allowableValues = "pix", example = "pix") @NotBlank @Pattern(regexp = "pix") String method
) {
}
