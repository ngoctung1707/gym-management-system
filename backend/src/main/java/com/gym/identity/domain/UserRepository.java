package com.gym.identity.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

    User save(User user);

    boolean existsByEmail(String email);

    @Query("select count(u) > 0 from User u where u.role.code = :roleCode and u.email <> :email")
    boolean existsByRoleExceptEmail(String roleCode, String email);

    /** Đã chuẩn hóa bằng {@link LoginIdentifier}. */
    @Query("select u.id from User u where u.email = :identifier or u.phone = :identifier")
    Optional<Long> findIdByEmailOrPhone(String identifier);

    @Query("select u from User u join fetch u.role r left join fetch r.permissions where u.id = :id")
    Optional<User> findWithPermissions(Long id);

    /**
     * Khóa dòng người dùng: đăng nhập, làm mới, đăng xuất, đổi mật khẩu của một người chạy lần lượt. Gọi trước khi đọc
     * token để thấy dữ liệu mới nhất.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(Long id);
}
