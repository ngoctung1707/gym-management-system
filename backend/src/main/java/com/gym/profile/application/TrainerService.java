package com.gym.profile.application;

import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.AccountDetails;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import com.gym.profile.TrainerAssignments;
import com.gym.profile.domain.Trainer;
import com.gym.profile.domain.TrainerDetails;
import com.gym.profile.domain.TrainerRepository;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin quản lý huấn luyện viên (UC-ADM-02). Tạo và sửa không mở transaction ở đây, vì mật khẩu tạm được gửi qua email
 * trước khi ghi.
 */
@Service
public class TrainerService {

    private static final String AUDIT_TARGET = "Trainer";

    private final TrainerRepository trainers;
    private final TrainerAssignments assignments;
    private final IdentityApi accounts;
    private final AuditService audit;

    TrainerService(
            TrainerRepository trainers, TrainerAssignments assignments, IdentityApi accounts, AuditService audit) {
        this.trainers = trainers;
        this.assignments = assignments;
        this.accounts = accounts;
        this.audit = audit;
    }

    /** Theo tên. */
    @Transactional(readOnly = true)
    public List<TrainerView> list() {
        List<Trainer> all = trainers.findAll();
        Map<Long, AccountInfo> users = accounts.findAccounts(all.stream().map(Trainer::userId).toList());
        Map<Long, Integer> counts = assignments.memberCounts();
        Collator vietnamese = Collator.getInstance(Locale.of("vi"));
        return all.stream()
                .map(trainer -> new TrainerView(
                        trainer.id(),
                        users.get(trainer.userId()),
                        trainer.details(),
                        counts.getOrDefault(trainer.id(), 0)))
                .sorted(Comparator.<TrainerView, String>comparing(view -> view.account().fullName(), vietnamese)
                        .thenComparing(TrainerView::trainerId))
                .toList();
    }

    public TrainerView create(long adminId, AccountDetails account, TrainerDetails details) {
        AtomicLong id = new AtomicLong();
        accounts.createTrainer(account, userId -> {
            id.set(trainers.save(new Trainer(userId, details)).id());
            audit.record(adminId, "TRAINER_CREATED", AUDIT_TARGET, id.get(), null);
        });
        return view(id.get());
    }

    public TrainerView update(long adminId, long trainerId, AccountDetails account, TrainerDetails details) {
        accounts.updateTrainer(find(trainerId).userId(), account, () -> {
            trainers.lockById(trainerId).orElseThrow().update(details);
            audit.record(adminId, "TRAINER_UPDATED", AUDIT_TARGET, trainerId, null);
        });
        return view(trainerId);
    }

    /** Khóa {@code trainer} trước khi đếm, để không ai được phân công xen vào giữa. */
    @Transactional
    public TrainerView lock(long adminId, long trainerId, String reason) {
        Trainer trainer = lockRow(trainerId);
        if (assignments.memberCount(trainerId) > 0) {
            throw new BusinessException(ErrorCode.TRAINER_HAS_MEMBERS);
        }
        if (accounts.lock(trainer.userId())) {
            audit.record(adminId, "TRAINER_LOCKED", AUDIT_TARGET, trainerId, Map.of("reason", reason));
        }
        return view(trainerId);
    }

    @Transactional
    public TrainerView unlock(long adminId, long trainerId) {
        if (accounts.unlock(lockRow(trainerId).userId())) {
            audit.record(adminId, "TRAINER_UNLOCKED", AUDIT_TARGET, trainerId, null);
        }
        return view(trainerId);
    }

    private Trainer lockRow(long trainerId) {
        return trainers.lockById(trainerId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private Trainer find(long trainerId) {
        return trainers.findById(trainerId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private TrainerView view(long trainerId) {
        Trainer trainer = find(trainerId);
        return new TrainerView(
                trainerId,
                accounts.findAccounts(List.of(trainer.userId())).get(trainer.userId()),
                trainer.details(),
                assignments.memberCount(trainerId));
    }
}
