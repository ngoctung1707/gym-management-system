package com.gym.identity.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface RoleRepository extends Repository<Role, Long> {

    Optional<Role> findByCode(String code);
}
