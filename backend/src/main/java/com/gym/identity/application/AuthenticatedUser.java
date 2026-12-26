package com.gym.identity.application;

import com.gym.identity.CurrentUser;
import java.util.Set;

public record AuthenticatedUser(CurrentUser user, Set<String> permissions) {
}
