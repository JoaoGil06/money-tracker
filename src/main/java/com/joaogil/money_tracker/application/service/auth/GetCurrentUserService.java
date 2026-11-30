package com.joaogil.money_tracker.application.service.auth;

import com.joaogil.money_tracker.application.port.in.auth.CurrentUserResult;
import com.joaogil.money_tracker.application.port.in.auth.GetCurrentUser;
import com.joaogil.money_tracker.application.port.out.auth.CurrentUser;
import com.joaogil.money_tracker.application.port.out.persistence.UserRepository;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
public class GetCurrentUserService implements GetCurrentUser {
    private final CurrentUser currentuser;
    private final UserRepository userRepository;

    GetCurrentUserService(CurrentUser currentUser, UserRepository userRepository) {
        this.currentuser = currentUser;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResult me() {
        var user = userRepository.findById(currentuser.id()).orElseThrow(() -> new NotFoundException("user"));

        return new CurrentUserResult(user.id().value(), user.name(), user.email().value(), user.createdAt());
    }

}
