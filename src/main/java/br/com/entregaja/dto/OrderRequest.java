package br.com.entregaja.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record OrderRequest(
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        @NotBlank String deliveryAddress,
        @Size(max = 40) String couponCode,
        /** UUID gerado pelo cliente; estabiliza a chave de idempotencia do pagamento. */
        @Size(max = 100) String requestId,
        Long customerId,
        Double deliveryLatitude,
        Double deliveryLongitude,
        @NotEmpty List<@Valid Item> items
) {
    public record Item(@NotNull Long productId, @NotNull @Min(1) @Max(30) Integer quantity) {}
}
