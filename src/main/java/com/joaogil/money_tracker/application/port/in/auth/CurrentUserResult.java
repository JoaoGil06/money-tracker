package com.joaogil.money_tracker.application.port.in.auth;

import java.time.Instant;
import java.util.UUID;

public record CurrentUserResult(UUID id, String name, String email, Instant createdAT) {
}
