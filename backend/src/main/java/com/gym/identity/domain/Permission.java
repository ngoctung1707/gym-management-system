package com.gym.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Chỉ đọc: danh mục quyền do migration tạo. */
@Entity
public class Permission {

    @Id
    private Long id;

    private String code;

    protected Permission() {
    }

    public String code() {
        return code;
    }
}
