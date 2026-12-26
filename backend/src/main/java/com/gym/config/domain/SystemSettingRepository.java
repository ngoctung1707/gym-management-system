package com.gym.config.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface SystemSettingRepository extends Repository<SystemSetting, String> {

    Optional<SystemSetting> findById(String key);
}
