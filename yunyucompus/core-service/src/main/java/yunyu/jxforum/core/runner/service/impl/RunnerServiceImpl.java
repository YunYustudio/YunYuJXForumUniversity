package yunyu.jxforum.core.runner.service.impl;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.runner.dto.AdminRunnerCertifyRequest;
import yunyu.jxforum.core.runner.dto.RealnameCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerProfileQuery;
import yunyu.jxforum.core.runner.entity.RunnerIdentity;
import yunyu.jxforum.core.runner.entity.RunnerProfile;
import yunyu.jxforum.core.runner.mapper.RunnerIdentityMapper;
import yunyu.jxforum.core.runner.mapper.RunnerProfileMapper;
import yunyu.jxforum.core.runner.service.RunnerService;
import yunyu.jxforum.core.runner.vo.RunnerProfileVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.client.IdentityVerifyClient;
import yunyu.jxforum.core.support.client.IdentityVerifyProperties;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 跑腿员服务实现（设计文档 4.3）。
 * <p>校园认证（certify_status）+ 实名认证（realname_status + runner_identity 表）。
 * 接单前置条件：双认证均 approved。实名认证通过第三方核验（腾讯云慧眼）+ HMAC-SHA256 绑定防一证多号。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RunnerServiceImpl implements RunnerService {

    private static final Set<String> HANDLE_STATUS = Set.of(
            CoreConstants.RUNNER_CERTIFY_APPROVED,
            CoreConstants.RUNNER_CERTIFY_REJECTED);

    private final RunnerProfileMapper runnerProfileMapper;
    private final RunnerIdentityMapper runnerIdentityMapper;
    private final UserService userService;
    private final IdentityVerifyClient identityVerifyClient;
    private final IdentityVerifyProperties identityProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RunnerProfileVO certify(Long userId, RunnerCertifyRequest request) {
        userService.requireActiveUser(userId);
        RunnerProfile existing = selectByUserId(userId);
        if (existing != null && (CoreConstants.RUNNER_CERTIFY_SUBMITTED.equals(existing.getCertifyStatus())
                || CoreConstants.RUNNER_CERTIFY_APPROVED.equals(existing.getCertifyStatus()))) {
            throw BizException.of(ResultCode.BIZ_RUNNER_ALREADY_APPLIED);
        }

        RunnerProfile profile = existing != null ? existing : new RunnerProfile();
        profile.setUserId(userId);
        profile.setSchoolId(request.getSchoolId());
        profile.setCampusId(request.getCampusId());
        profile.setStudentId(request.getStudentId());
        profile.setCertifyStatus(CoreConstants.RUNNER_CERTIFY_SUBMITTED);
        profile.setRejectReason(null);
        profile.setCertifiedAt(null);
        if (existing == null) {
            profile.setRealnameStatus(CoreConstants.RUNNER_REALNAME_NONE);
            profile.setTotalOrders(0);
            profile.setTotalCompleted(0);
            profile.setTotalCancelled(0);
            runnerProfileMapper.insert(profile);
        } else {
            runnerProfileMapper.updateById(profile);
        }
        log.info("[RUNNER] 提交校园认证 userId={} school={} campus={}", userId, request.getSchoolId(), request.getCampusId());
        return getProfile(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RunnerProfileVO realnameCertify(Long userId, RealnameCertifyRequest request) {
        userService.requireActiveUser(userId);
        RunnerProfile profile = selectByUserId(userId);
        if (profile == null) {
            throw BizException.of(ResultCode.BIZ_CAMPUS_NOT_CERTIFIED);
        }
        if (CoreConstants.RUNNER_REALNAME_APPROVED.equals(profile.getRealnameStatus())) {
            throw BizException.of(ResultCode.BIZ_REALNAME_ALREADY_VERIFIED);
        }

        // 1. 调用第三方核验
        IdentityVerifyClient.IdentityVerifyResult result;
        try {
            result = identityVerifyClient.verify(request.getRealName(), request.getIdCard());
        } catch (BizException e) {
            log.warn("[RUNNER] 实名核验异常 userId={} realName={}", userId, request.getRealName());
            throw e;
        }

        if (!result.verified()) {
            // 核验不通过：标记 rejected
            RunnerProfile rejectPatch = new RunnerProfile();
            rejectPatch.setId(profile.getId());
            rejectPatch.setRealnameStatus(CoreConstants.RUNNER_REALNAME_REJECTED);
            runnerProfileMapper.updateById(rejectPatch);
            log.warn("[RUNNER] 实名核验未通过 userId={} realName={}", userId, request.getRealName());
            throw BizException.of(ResultCode.BIZ_REALNAME_VERIFY_FAILED);
        }

        // 2. HMAC 摘要 + 防一证多号
        String hmac = identityVerifyClient.idCardHmac(request.getIdCard());
        RunnerIdentity existingIdentity = runnerIdentityMapper.selectOne(
                Wrappers.<RunnerIdentity>lambdaQuery().eq(RunnerIdentity::getIdCardHmac, hmac));
        if (existingIdentity != null && !Objects.equals(existingIdentity.getUserId(), userId)) {
            log.warn("[RUNNER] 身份证已被其他账号绑定 userId={} hmac={}", userId, hmac);
            throw BizException.of(ResultCode.BIZ_IDENTITY_ALREADY_BOUND);
        }

        // 3. 写入/更新实名绑定记录
        long now = System.currentTimeMillis();
        RunnerIdentity identity = existingIdentity != null ? existingIdentity : new RunnerIdentity();
        identity.setUserId(userId);
        identity.setIdCardHmac(hmac);
        identity.setIdCardLast4(result.idCardLast4());
        identity.setVerifiedName(result.verifiedName());
        identity.setProvider(identityProperties.isMockEnabled()
                ? CoreConstants.IDENTITY_PROVIDER_MOCK
                : CoreConstants.IDENTITY_PROVIDER_TENCENT);
        identity.setStatus(CoreConstants.RUNNER_IDENTITY_ACTIVE);
        identity.setConsentVersion(request.getConsentVersion());
        identity.setConsentedAt(now);
        identity.setVerifiedAt(now);
        if (existingIdentity == null) {
            runnerIdentityMapper.insert(identity);
        } else {
            runnerIdentityMapper.updateById(identity);
        }

        // 4. 更新档案实名状态
        RunnerProfile patch = new RunnerProfile();
        patch.setId(profile.getId());
        patch.setRealnameStatus(CoreConstants.RUNNER_REALNAME_APPROVED);
        patch.setIdentityName(result.verifiedName());
        patch.setIdentityIdLast4(result.idCardLast4());
        runnerProfileMapper.updateById(patch);

        log.info("[RUNNER] 实名认证通过 userId={} name={} last4={}", userId, result.verifiedName(), result.idCardLast4());
        return getProfile(userId);
    }

    @Override
    public RunnerProfileVO getProfile(Long userId) {
        RunnerProfile profile = selectByUserId(userId);
        if (profile == null) {
            return RunnerProfileVO.none(userId);
        }
        RunnerProfileVO vo = RunnerProfileVO.of(profile);
        vo.setNickname(nicknameOf(userId));
        return vo;
    }

    @Override
    public PageResult<RunnerProfileVO> adminPage(RunnerProfileQuery query) {
        // keyword 命中昵称时，先从用户主表取 userId 集合（昵称存于 user 表）
        Set<Long> nicknameUserIds = StringUtils.hasText(query.getKeyword())
                ? userService.userIdsByNickname(query.getKeyword().trim())
                : null;
        LambdaQueryWrapper<RunnerProfile> wrapper = Wrappers.<RunnerProfile>lambdaQuery()
                .eq(StringUtils.hasText(query.getCertifyStatus()), RunnerProfile::getCertifyStatus, query.getCertifyStatus())
                .eq(query.getSchoolId() != null, RunnerProfile::getSchoolId, query.getSchoolId())
                .eq(query.getCampusId() != null, RunnerProfile::getCampusId, query.getCampusId())
                .eq(query.getUserId() != null, RunnerProfile::getUserId, query.getUserId())
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(RunnerProfile::getStudentId, query.getKeyword())
                        .or(nicknameUserIds != null && !nicknameUserIds.isEmpty(),
                                w2 -> w2.in(RunnerProfile::getUserId, nicknameUserIds)))
                .orderByDesc(RunnerProfile::getId);
        Page<RunnerProfile> page = runnerProfileMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<RunnerProfileVO> list = page.getRecords().stream().map(RunnerProfileVO::of).toList();
        Map<Long, UserBriefVO> briefs = userService.briefMap(list.stream().map(RunnerProfileVO::getUserId).toList());
        list.forEach(vo -> {
            UserBriefVO b = briefs.get(vo.getUserId());
            if (b != null) {
                vo.setNickname(b.getNickname());
            }
        });
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminHandle(Long adminId, Long id, AdminRunnerCertifyRequest request) {
        if (!HANDLE_STATUS.contains(request.getStatus())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "审核结果仅支持 approved/rejected");
        }
        RunnerProfile profile = runnerProfileMapper.selectById(id);
        if (profile == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        if (!CoreConstants.RUNNER_CERTIFY_SUBMITTED.equals(profile.getCertifyStatus())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "仅待审核(submitted)状态可操作");
        }
        RunnerProfile patch = new RunnerProfile();
        patch.setId(id);
        patch.setCertifyStatus(request.getStatus());
        if (CoreConstants.RUNNER_CERTIFY_APPROVED.equals(request.getStatus())) {
            patch.setCertifiedAt(System.currentTimeMillis());
            patch.setRejectReason(null);
        } else {
            patch.setRejectReason(request.getRejectReason());
        }
        runnerProfileMapper.updateById(patch);
        log.info("[ADMIN] 审核跑腿员 id={} {} -> {} adminId={}", id, profile.getCertifyStatus(), request.getStatus(), adminId);
    }

    @Override
    public void requireCertified(Long userId) {
        RunnerProfile profile = selectByUserId(userId);
        if (profile == null || !CoreConstants.RUNNER_CERTIFY_APPROVED.equals(profile.getCertifyStatus())) {
            throw BizException.of(ResultCode.BIZ_RUNNER_NOT_CERTIFIED);
        }
        if (!CoreConstants.RUNNER_REALNAME_APPROVED.equals(profile.getRealnameStatus())) {
            throw BizException.of(ResultCode.BIZ_RUNNER_NOT_REALNAMED);
        }
    }

    @Override
    public Long getCertifiedCampusId(Long userId) {
        RunnerProfile profile = selectByUserId(userId);
        if (profile == null || !CoreConstants.RUNNER_CERTIFY_APPROVED.equals(profile.getCertifyStatus())) {
            return null;
        }
        return profile.getCampusId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrTotalOrders(Long userId) {
        incr(userId, "orders");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrTotalCompleted(Long userId) {
        incr(userId, "completed");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrTotalCancelled(Long userId) {
        incr(userId, "cancelled");
    }

    /* ================================================================ 内部方法 */

    private void incr(Long userId, String kind) {
        RunnerProfile profile = selectByUserId(userId);
        if (profile == null) {
            return;
        }
        // 原子自增，避免「读-改-写」并发丢更新（接单与确认几乎同时发生时尤其明显）
        String column = "orders".equals(kind) ? "total_orders"
                : "completed".equals(kind) ? "total_completed" : "total_cancelled";
        runnerProfileMapper.update(null, Wrappers.<RunnerProfile>lambdaUpdate()
                .setSql(column + " = " + column + " + 1")
                .set(RunnerProfile::getUpdatedAt, System.currentTimeMillis())
                .eq(RunnerProfile::getId, profile.getId())
                .eq(RunnerProfile::getUserId, userId));
    }

    private RunnerProfile selectByUserId(Long userId) {
        return runnerProfileMapper.selectOne(Wrappers.<RunnerProfile>lambdaQuery()
                .eq(RunnerProfile::getUserId, userId));
    }

    private String nicknameOf(Long userId) {
        UserBriefVO brief = userService.briefMap(java.util.List.of(userId)).get(userId);
        return brief != null ? brief.getNickname() : null;
    }
}
