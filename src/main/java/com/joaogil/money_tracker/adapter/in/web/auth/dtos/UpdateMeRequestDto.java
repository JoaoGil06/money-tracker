package com.joaogil.money_tracker.adapter.in.web.auth.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMeRequestDto(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email
) {
}
