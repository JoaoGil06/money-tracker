package com.joaogil.money_tracker.application.service.auth;

import com.joaogil.money_tracker.application.port.in.auth.UpdateCurrentUserCommand;
import com.joaogil.money_tracker.application.service.fakes.FakeCurrentUser;
import com.joaogil.money_tracker.application.service.fakes.InMemoryUserRepository;
import com.joaogil.money_tracker.domain.exception.ConflictException;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import com.joaogil.money_tracker.domain.exception.ValidationException;
import com.joaogil.money_tracker.domain.model.User;
import com.joaogil.money_tracker.domain.vo.Email;
import com.joaogil.money_tracker.domain.vo.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateCurrentUserServiceTest {
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final FakeCurrentUser currentUser = new FakeCurrentUser();
    private final UpdateCurrentUserService service = new UpdateCurrentUserService(currentUser, users);
    private User rita;
    private User joao;

    @BeforeEach
    void seed() {
        rita = users.save(User.create("Rita", new Email("rita@example.com"), "h", Instant.now()));
        joao = users.save(User.create("João", new Email("joao@example.com"), "h", Instant.now()));
        currentUser.current = joao.id();
    }

    @Test
    void R8_updatesOnlyTheUserIdentifiedByCurrentUser() {
        var result = service.update(new UpdateCurrentUserCommand("João Gil", "joao.gil@example.com"));

        assertThat(result.id()).isEqualTo(joao.id().value());
        assertThat(result.name()).isEqualTo("João Gil");
        assertThat(result.email()).isEqualTo("joao.gil@example.com");
        assertThat(users.store.get(joao.id()).email()).isEqualTo(new Email("joao.gil@example.com"));
        assertThat(users.store.get(rita.id()).name()).isEqualTo("Rita");                  // untouched
        assertThat(users.store.get(rita.id()).email()).isEqualTo(new Email("rita@example.com"));
    }

    @Test
    void R11_rejectsAnEmailThatBelongsToAnotherUser() {
        assertThatThrownBy(() -> service.update(new UpdateCurrentUserCommand("João", "rita@example.com")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("email already registered");
        assertThat(users.store.get(joao.id()).email()).isEqualTo(new Email("joao@example.com"));
    }

    @Test
    void R11_rejectsAnotherUsersEmailInDifferentCase() {
        assertThatThrownBy(() -> service.update(new UpdateCurrentUserCommand("João", "  RITA@Example.COM ")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void keepingTheOwnEmailIsNotAConflict() {
        var result = service.update(new UpdateCurrentUserCommand("Só muda o nome", "JOAO@example.com"));

        assertThat(result.name()).isEqualTo("Só muda o nome");
        assertThat(result.email()).isEqualTo("joao@example.com");
    }

    @Test
    void keepsCreatedAtAndPasswordHash() {
        service.update(new UpdateCurrentUserCommand("João Gil", "joao.gil@example.com"));

        var stored = users.store.get(joao.id());
        assertThat(stored.createdAt()).isEqualTo(joao.createdAt());
        assertThat(stored.passwordHash()).isEqualTo("h");
    }

    @Test
    void rejectsBlankName() {
        assertThatThrownBy(() -> service.update(new UpdateCurrentUserCommand(" ", "joao@example.com")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void throwsNotFoundWhenTheTokenUserNoLongerExists() {
        currentUser.current = UserId.newId();
        assertThatThrownBy(() -> service.update(new UpdateCurrentUserCommand("X", "x@example.com")))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("user not found");
    }
}