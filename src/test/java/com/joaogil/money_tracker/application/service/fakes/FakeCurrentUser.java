// FakeCurrentUser.java
package com.joaogil.money_tracker.application.service.fakes;

import com.joaogil.money_tracker.application.port.out.auth.CurrentUser;
import com.joaogil.money_tracker.domain.vo.UserId;

public class FakeCurrentUser implements CurrentUser {
    public UserId current;
    @Override public UserId id() { return current; }
}