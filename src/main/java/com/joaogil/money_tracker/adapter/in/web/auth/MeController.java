package com.joaogil.money_tracker.adapter.in.web.auth;

import com.joaogil.money_tracker.adapter.in.web.auth.dtos.MeResponseDto;
import com.joaogil.money_tracker.application.port.in.auth.GetCurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {
    private final GetCurrentUser getCurrentUser;

    // Injetar os services
    MeController(GetCurrentUser getCurrentUser) {
        this.getCurrentUser = getCurrentUser;
    }

    @GetMapping
    MeResponseDto me() {
        // Executar o Service
        var me = getCurrentUser.me();

        return new MeResponseDto(me.id(), me.name(), me.email(), me.createdAT());
    }

}
