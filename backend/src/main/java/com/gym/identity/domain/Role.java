package com.gym.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Chỉ đọc: vai trò và quyền của vai trò do migration tạo. */
@Entity
public class Role {

    public static final String ADMIN = "ADMIN";
    public static final String MEMBER = "MEMBER";
    public static final String TRAINER = "TRAINER";

    @Id
    private Long id;

    private String code;

    @ManyToMany
    @JoinTable(
            name = "role_permission",
            joinColumns = @JoinColumn(name = "role_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> permissions = new LinkedHashSet<>();

    protected Role() {
    }

    public String code() {
        return code;
    }

    public Set<String> permissionCodes() {
        return permissions.stream().map(Permission::code).collect(Collectors.toCollection(TreeSet::new));
    }
}
