package com.joaogil.money_tracker.application.service.auth;

import com.joaogil.money_tracker.application.service.fakes.FakeCurrentUser;
import com.joaogil.money_tracker.application.service.fakes.InMemoryUserRepository;
import com.joaogil.money_tracker.domain.exception.NotFoundException;
import com.joaogil.money_tracker.domain.model.User;
import com.joaogil.money_tracker.domain.vo.Email;
import com.joaogil.money_tracker.domain.vo.UserId;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetCurrentUserServiceTest {
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final FakeCurrentUser currentUser = new FakeCurrentUser();
    private final GetCurrentUserService service = new GetCurrentUserService(currentUser, users);

    @Test
    void R8_returnsOnlyTheUserIdentifiedByCurrentUser() {
        var a = users.save(User.create("Rita", new Email("rita@example.com"), "h", Instant.now()));
        var b = users.save(User.create("Joao", new Email("joao@example.com"), "h", Instant.now()));
        currentUser.current = b.id();

        var me = service.me();

        assertThat(me.id()).isEqualTo(b.id().value()).isNotEqualTo(a.id().value());
        assertThat(me.email()).isEqualTo("joao@example.com");
    }

    @Test
    void throwsNotFoundWhenTheTokenUserNoLongerExists() {
        currentUser.current = UserId.newId();
        assertThatThrownBy(service::me).isInstanceOf(NotFoundException.class).hasMessage("user not found");
    }
}