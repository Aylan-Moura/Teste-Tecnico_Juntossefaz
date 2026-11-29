package br.com.lojapix.order;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
    @NotNull @Positive Long productId,
    @NotBlank @Size(max = 120) @Pattern(regexp = "[^\\p{Cntrl}]+") String payerName,
    @NotBlank @Email @Size(max = 254) @Pattern(regexp = "[^\\p{Cntrl}]+") String payerEmail,
    @NotBlank @Pattern(regexp = "pix") String method
) {
}
