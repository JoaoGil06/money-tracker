package com.joaogil.money_tracker.application.service.auth;

import com.joaogil.money_tracker.application.port.in.auth.CurrentUserResult;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUser;
import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUserCommand;
import com.joaogil.money_tracker.application.port.out.auth.CurrentUser;
import com.joaogil.money_tracker.application.port.out.persistence.UserRepository;
import com.joaogil.money_tracker.domain.exception.ConflictException;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import com.joaogil.money_tracker.domain.model.User;
import com.joaogil.money_tracker.domain.vo.Email;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateCurrentUserService implements UpdateCurrentUser {
    private final CurrentUser currentUser;
    private final UserRepository userRepository;

    UpdateCurrentUserService(CurrentUser currentUser, UserRepository userRepository) {
        this.currentUser = currentUser;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public CurrentUserResult update(UpdateCurrentUserCommand command) {
        String inputName = command.name();
        String inputEmail = command.email();

        var user = userRepository.findById(currentUser.id()).orElseThrow(() -> new NotFoundException("user"));
        var newEmail = new Email(inputEmail);

        boolean isInputEqualsToUserEmail = !newEmail.equals(user.email());
        boolean emailAlreadyExistsInDb = userRepository.existsByEmail(newEmail);

        // Só validas quando o email foi mesmo alterado, porque se não, o utilizador vai conflitar consigo mesmo na base de dados
        if( isInputEqualsToUserEmail && emailAlreadyExistsInDb) {
            throw new ConflictException("email already registered");
        }

        User updatedUserDomain = user.updateProfile(inputName, newEmail);
        var updatedUser = userRepository.update(updatedUserDomain);

        return new CurrentUserResult(updatedUser.id().value(), updatedUser.name(), updatedUser.email().value(), updatedUser.createdAt());

    }



}
