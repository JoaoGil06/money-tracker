package com.joaogil.money_tracker.application.port.in.auth;

public record UpdateCurrentUserCommand(String name, String email) {
}
