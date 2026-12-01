package com.joaogil.money_tracker.adapter.in.web.auth;

import com.joaogil.money_tracker.adapter.in.web.auth.dtos.MeResponseDto;
import com.joaogil.money_tracker.adapter.in.web.auth.dtos.UpdateMeRequestDto;
import com.joaogil.money_tracker.application.port.in.auth.GetCurrentUser;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUser;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUserCommand;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/me")
public class MeController {
    private final GetCurrentUser getCurrentUser;
    private final UpdateCurrentUser updateCurrentUser;

    // Injetar os services
    MeController(GetCurrentUser getCurrentUser, UpdateCurrentUser updateCurrentUser) {
        this.getCurrentUser = getCurrentUser;
        this.updateCurrentUser = updateCurrentUser;
    }

    @GetMapping
    MeResponseDto me() {
        // Executar o Service
        var me = getCurrentUser.me();

        return new MeResponseDto(me.id(), me.name(), me.email(), me.createdAT());
    }

    @PutMapping
    MeResponseDto update(@Valid @RequestBody UpdateMeRequestDto request) {
        UpdateCurrentUserCommand command = new UpdateCurrentUserCommand(request.name(), request.email());

        var me = updateCurrentUser.update(command);

        return new MeResponseDto(me.id(), me.name(), me.email(), me.createdAT());
    }

}
