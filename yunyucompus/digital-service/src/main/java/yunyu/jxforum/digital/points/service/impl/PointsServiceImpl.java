package yunyu.jxforum.digital.points.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.points.entity.PointsAccount;
import yunyu.jxforum.digital.points.entity.PointsRecord;
import yunyu.jxforum.digital.points.mapper.PointsAccountMapper;
import yunyu.jxforum.digital.points.mapper.PointsRecordMapper;
import yunyu.jxforum.digital.points.service.PointsService;
import yunyu.jxforum.digital.points.vo.PointsAccountVO;
import yunyu.jxforum.digital.points.vo.PointsRecordVO;

/**
 * 积分服务实现（乐观锁防并发，流水只追加）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    /** 过期扫描默认批量：一轮 200 条，够日常增量又不至于长事务锁表。 */
    private static final int DEFAULT_EXPIRE_BATCH = 200;
    /** 过期扫描批量硬上限：调用方传再大也削到 500，防止一次事务扫穿全表。 */
    private static final int MAX_EXPIRE_BATCH = 500;

    private final PointsAccountMapper accountMapper;
    private final PointsRecordMapper recordMapper;

    @Override
    public PointsAccountVO account(Long userId) {
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc == null) {
            PointsAccountVO zero = new PointsAccountVO();
            zero.setUserId(userId);
            zero.setTotalEarned(0);
            zero.setTotalSpent(0);
            zero.setBalance(0);
            zero.setFrozen(0);
            return zero;
        }
        return PointsAccountVO.of(acc);
    }

    @Override
    public PageResult<PointsRecordVO> records(Long userId, int page, int size) {
        Page<PointsRecord> p = recordMapper.selectPage(Page.of(page, size),
                Wrappers.<PointsRecord>lambdaQuery()
                        .eq(PointsRecord::getUserId, userId)
                        .orderByDesc(PointsRecord::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(PointsRecordVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deduct(Long userId, int points, String bizType, String bizId, String description) {
        if (points <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "扣减积分必须为正数");
        }
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc == null || acc.getBalance() == null || acc.getBalance() < points) {
            throw BizException.of(ResultCode.POINTS_BALANCE_NOT_ENOUGH);
        }
        int newBalance = acc.getBalance() - points;
        int newSpent = (acc.getTotalSpent() == null ? 0 : acc.getTotalSpent()) + points;
        int rows = accountMapper.update(null, Wrappers.<PointsAccount>lambdaUpdate()
                .eq(PointsAccount::getId, acc.getId())
                .eq(PointsAccount::getVersion, acc.getVersion())
                .set(PointsAccount::getBalance, newBalance)
                .set(PointsAccount::getTotalSpent, newSpent)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.POINTS_CONCURRENT_CONFLICT);
        }
        insertRecord(userId, "spend", bizType, -points, newBalance, bizId, description);
        log.info("[POINTS] 扣减 userId={} points={} bizType={} balance={}", userId, points, bizType, newBalance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void earn(Long userId, int points, String bizType, String bizId, String description) {
        if (points <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "增加积分必须为正数");
        }
        // 幂等校验：同一 ref_id（bizId）的入账流水已存在则跳过，防止事件重投导致重复发奖
        if (bizId != null && !bizId.isBlank()) {
            Long existing = recordMapper.selectCount(Wrappers.<PointsRecord>lambdaQuery()
                    .eq(PointsRecord::getRefId, bizId)
                    .eq(PointsRecord::getType, "earn"));
            if (existing > 0) {
                log.info("[POINTS] 幂等跳过：ref_id={} 已入账", bizId);
                return;
            }
        }
        PointsAccount acc = getOrCreateAccount(userId);
        int newBalance = (acc.getBalance() == null ? 0 : acc.getBalance()) + points;
        int newEarned = (acc.getTotalEarned() == null ? 0 : acc.getTotalEarned()) + points;
        int rows = accountMapper.update(null, Wrappers.<PointsAccount>lambdaUpdate()
                .eq(PointsAccount::getId, acc.getId())
                .eq(PointsAccount::getVersion, acc.getVersion())
                .set(PointsAccount::getBalance, newBalance)
                .set(PointsAccount::getTotalEarned, newEarned)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.POINTS_CONCURRENT_CONFLICT);
        }
        insertRecord(userId, "earn", bizType, points, newBalance, bizId, description);
        log.info("[POINTS] 入账 userId={} points={} bizType={} balance={}", userId, points, bizType, newBalance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void freeze(Long userId, int points, String bizType, String bizId, String description) {
        if (points <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "冻结积分必须为正数");
        }
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc == null) {
            throw BizException.of(ResultCode.POINTS_ACCOUNT_NOT_FOUND);
        }
        int balance = acc.getBalance() == null ? 0 : acc.getBalance();
        // 冻结前校验余额：冻结的积分必须从可用余额中占用，不能冻结超过余额的量
        if (balance < points) {
            throw BizException.of(ResultCode.POINTS_BALANCE_NOT_ENOUGH);
        }
        int newFrozen = (acc.getFrozen() == null ? 0 : acc.getFrozen()) + points;
        int rows = accountMapper.update(null, Wrappers.<PointsAccount>lambdaUpdate()
                .eq(PointsAccount::getId, acc.getId())
                .eq(PointsAccount::getVersion, acc.getVersion())
                .set(PointsAccount::getFrozen, newFrozen)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.POINTS_CONCURRENT_CONFLICT);
        }
        insertRecord(userId, "freeze", bizType, points, balance, bizId, description);
        log.info("[POINTS] 冻结 userId={} points={} bizType={} frozen={}", userId, points, bizType, newFrozen);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductFromFrozen(Long userId, int points, String bizType, String bizId, String description) {
        if (points <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "扣减积分必须为正数");
        }
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc == null) {
            throw BizException.of(ResultCode.POINTS_ACCOUNT_NOT_FOUND);
        }
        int balance = acc.getBalance() == null ? 0 : acc.getBalance();
        int frozen = acc.getFrozen() == null ? 0 : acc.getFrozen();
        if (balance < points || frozen < points) {
            throw BizException.of(ResultCode.POINTS_CONCURRENT_CONFLICT);
        }
        int newBalance = balance - points;
        int newFrozen = frozen - points;
        int newSpent = (acc.getTotalSpent() == null ? 0 : acc.getTotalSpent()) + points;
        int rows = accountMapper.update(null, Wrappers.<PointsAccount>lambdaUpdate()
                .eq(PointsAccount::getId, acc.getId())
                .eq(PointsAccount::getVersion, acc.getVersion())
                .set(PointsAccount::getBalance, newBalance)
                .set(PointsAccount::getFrozen, newFrozen)
                .set(PointsAccount::getTotalSpent, newSpent)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.POINTS_CONCURRENT_CONFLICT);
        }
        insertRecord(userId, "spend", bizType, -points, newBalance, bizId, description);
        log.info("[POINTS] 冻结扣减 userId={} points={} bizType={} balance={}", userId, points, bizType, newBalance);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expireScan(int batchSize) {
        int size = batchSize <= 0 ? DEFAULT_EXPIRE_BATCH : Math.min(batchSize, MAX_EXPIRE_BATCH);
        long now = Instant.now().toEpochMilli();
        List<PointsRecord> expiring = recordMapper.selectList(Wrappers.<PointsRecord>lambdaQuery()
                .eq(PointsRecord::getExpired, 0)
                .gt(PointsRecord::getAmount, 0)
                .isNotNull(PointsRecord::getExpiryTime)
                .le(PointsRecord::getExpiryTime, now)
                .orderByAsc(PointsRecord::getId)
                .last("LIMIT " + size));
        if (expiring.isEmpty()) {
            return 0;
        }

        // 同一用户的多条过期流水合并成一次账户扣减，避免同一账户被乐观锁反复打架
        Map<Long, Integer> amountByUser = new LinkedHashMap<>();
        List<Long> recordIds = new ArrayList<>(expiring.size());
        for (PointsRecord rec : expiring) {
            recordIds.add(rec.getId());
            amountByUser.merge(rec.getUserId(), rec.getAmount(), Integer::sum);
        }

        amountByUser.forEach(this::expireForUser);

        recordMapper.update(null, Wrappers.<PointsRecord>lambdaUpdate()
                .in(PointsRecord::getId, recordIds)
                .set(PointsRecord::getExpired, 1));
        log.info("[POINTS] 过期扫描：作废流水 {} 条，涉及用户 {} 人", recordIds.size(), amountByUser.size());
        return recordIds.size();
    }

    /**
     * 扣减单个用户的过期积分。
     * <p>用 {@code GREATEST(balance - x, 0)} 原子扣减：过期积分可能已被消费掉一部分，
     * 硬减会把余额打成负数，那比"少扣一点"糟糕得多。
     * <p>加 version 条件防止与用户侧并发操作互相覆盖（lost update）。
     */
    private void expireForUser(Long userId, Integer amount) {
        if (userId == null || amount == null || amount <= 0) {
            return;
        }
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc == null) {
            return;
        }
        int balance = acc.getBalance() == null ? 0 : acc.getBalance();
        int actual = Math.min(balance, amount);
        if (actual <= 0) {
            return;
        }
        int rows = accountMapper.update(null, Wrappers.<PointsAccount>lambdaUpdate()
                .eq(PointsAccount::getId, acc.getId())
                .eq(PointsAccount::getVersion, acc.getVersion())
                .setSql("balance = GREATEST(balance - " + actual + ", 0)")
                .setSql("version = version + 1")
                .set(PointsAccount::getUpdatedAt, Instant.now().toEpochMilli()));
        if (rows == 0) {
            // 版本冲突：用户侧并发操作改了 version，跳过本条等下一轮重试
            log.warn("[POINTS] 过期扣减版本冲突 userId={}，跳过本轮", userId);
            return;
        }
        insertRecord(userId, "expire", "expire", -actual, balance - actual, null, "积分过期作废");
    }

    private void insertRecord(Long userId, String type, String source, int amount,
                              int balanceAfter, String refId, String description) {
        PointsRecord rec = new PointsRecord();
        rec.setUserId(userId);
        rec.setType(type);
        rec.setSource(source);
        rec.setAmount(amount);
        rec.setBalanceAfter(balanceAfter);
        rec.setDescription(description);
        rec.setRefId(refId);
        rec.setExpired(0);
        rec.setCreatedAt(Instant.now().toEpochMilli());
        recordMapper.insert(rec);
    }

    private PointsAccount getOrCreateAccount(Long userId) {
        PointsAccount acc = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                .eq(PointsAccount::getUserId, userId));
        if (acc != null) {
            return acc;
        }
        acc = new PointsAccount();
        acc.setUserId(userId);
        acc.setTotalEarned(0);
        acc.setTotalSpent(0);
        acc.setBalance(0);
        acc.setFrozen(0);
        acc.setVersion(0);
        acc.setSourceSystem("miniapp");
        acc.setCreatedAt(Instant.now().toEpochMilli());
        acc.setUpdatedAt(Instant.now().toEpochMilli());
        try {
            accountMapper.insert(acc);
        } catch (DuplicateKeyException e) {
            // 并发首建：回填已有行
            PointsAccount existing = accountMapper.selectOne(Wrappers.<PointsAccount>lambdaQuery()
                    .eq(PointsAccount::getUserId, userId));
            if (existing != null) {
                return existing;
            }
            throw e;
        }
        return acc;
    }
}
