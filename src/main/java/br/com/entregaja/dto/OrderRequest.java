package br.com.entregaja.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record OrderRequest(
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        @NotBlank String deliveryAddress,
        @Size(max = 40) String couponCode,
        @NotEmpty List<@Valid Item> items
) {
    public record Item(@NotNull Long productId, @NotNull @Min(1) @Max(30) Integer quantity) {}
}
