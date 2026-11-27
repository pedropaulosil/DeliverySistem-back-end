package br.com.entregaja.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
    @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Nome muito longo.") String name,
    @NotBlank(message = "Informe seu e-mail.") @Email(message = "E-mail inválido.") String email,
    @NotBlank(message = "Informe uma senha.") @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres.") String password
) {}
