package br.com.entregaja.dto;

import jakarta.validation.constraints.*;

public record ProfileRequest(
        @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Nome muito longo.") String name,
        @Size(max = 300, message = "Endereço muito longo.") String address,
        @Size(max = 30, message = "Telefone muito longo.") String phone
) {}
