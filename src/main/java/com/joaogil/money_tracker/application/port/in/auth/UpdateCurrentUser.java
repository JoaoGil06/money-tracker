package com.joaogil.money_tracker.application.port.in.auth;

public interface UpdateCurrentUser {
    CurrentUserResult update(UpdateCurrentUserCommand command);
}
