package com.gym.identity.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

    User save(User user);

    Optional<User> findById(Long id);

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

    @Query("select u from User u where u.email = :email or u.phone = :phone")
    List<User> findByEmailOrPhone(String email, String phone);

    @Query("select u from User u where u.id in :ids")
    List<User> findAllByIds(Collection<Long> ids);

    /** Khóa mọi tài khoản đang dùng email hoặc SĐT này, theo thứ tự cố định để không khóa chéo nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email or u.phone = :phone order by u.id")
    List<User> lockByEmailOrPhone(String email, String phone);

    /** Nơi gọi đã khóa dòng, xét trạng thái và xóa hồ sơ hội viên trước. */
    @Modifying(flushAutomatically = true)
    @Query("delete from User u where u.id in :ids and u.status = com.gym.identity.domain.UserStatus.PENDING_VERIFICATION")
    void deleteUnverified(Collection<Long> ids);
}
