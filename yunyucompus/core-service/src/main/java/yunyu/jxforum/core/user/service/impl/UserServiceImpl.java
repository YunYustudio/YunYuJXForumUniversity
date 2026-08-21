package yunyu.jxforum.core.user.service.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import cn.hutool.core.util.RandomUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.security.JwtProperties;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.school.entity.Campus;
import yunyu.jxforum.core.school.mapper.CampusMapper;
import yunyu.jxforum.core.support.client.PointsClient;
import yunyu.jxforum.core.support.client.WxAuthClient;
import yunyu.jxforum.core.support.client.WxSession;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.support.service.UgcImageRegistry;
import yunyu.jxforum.core.user.dto.AdminUserCreateRequest;
import yunyu.jxforum.core.user.dto.AdminUserQuery;
import yunyu.jxforum.core.user.dto.LoginRequest;
import yunyu.jxforum.core.user.dto.SwitchCampusRequest;
import yunyu.jxforum.core.user.dto.UpdateProfileRequest;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.entity.UserProfile;
import yunyu.jxforum.core.user.mapper.UserMapper;
import yunyu.jxforum.core.user.mapper.UserProfileMapper;
import yunyu.jxforum.core.user.service.UserLocation;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.AdminUserVO;
import yunyu.jxforum.core.user.vo.SwitchCampusVO;
import yunyu.jxforum.core.user.vo.UserBriefVO;
import yunyu.jxforum.core.user.vo.UserLoginVO;
import yunyu.jxforum.core.user.vo.UserProfileVO;

/**
 * 用户域服务实现。
 * <p>设计要点见《用户模块开发文档》第六、七章：
 * <ul>
 *   <li>登录靠 {@code uk_open_id} 兜底并发双插；</li>
 *   <li>审计时间与逻辑删除交给框架，不手动 set；</li>
 *   <li>切换校区是本模块唯一跨服务写，扣分失败整体回滚。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final CampusMapper campusMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final WxAuthClient wxAuthClient;
    private final PointsClient pointsClient;
    private final DomainEventPublisher eventPublisher;
    private final ContentAuditService contentAuditService;
    private final UgcImageRegistry ugcImageRegistry;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserLoginVO login(LoginRequest request) {
        WxSession session = wxAuthClient.code2Session(request.getCode());
        if (session == null || !StringUtils.hasText(session.openId())) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }

        boolean newUser = false;
        User user = selectByOpenId(session.openId());
        if (user == null) {
            user = createUser(session, request);
            newUser = true;
        }
        if (!CoreConstants.USER_STATUS_ACTIVE.equals(user.getStatus())) {
            throw BizException.of(ResultCode.AUTH_ACCOUNT_DISABLED);
        }

        // 只更新登录时间，避免整行覆盖把并发写掉
        User loginTouch = new User();
        loginTouch.setId(user.getId());
        loginTouch.setLastLoginAt(System.currentTimeMillis());
        if (session.unionId() != null && user.getUnionId() == null) {
            loginTouch.setUnionId(session.unionId());
        }
        userMapper.updateById(loginTouch);

        // 首次登录即注册：发欢迎通知。消费端按 bizKey=welcome:{userId} 幂等，重复发也只会有一条
        if (newUser) {
            eventPublisher.publish(CommonConstants.EVENT_USER_REGISTERED, DomainEventPublisher.payload(
                    "userId", user.getId(),
                    "nickname", user.getNickname()));
        }

        String token = jwtTokenProvider.issue(String.valueOf(user.getId()),
                Map.of("role", user.getRole(), "status", user.getStatus()));
        return UserLoginVO.of(token, jwtProperties.getExpiration(), user, newUser, currentCampusId(user.getId()));
    }

    @Override
    public UserProfileVO getMergedProfile(Long userId) {
        User user = requireActiveUser(userId);
        return UserProfileVO.merge(user, selectProfile(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserProfileVO updateProfile(Long userId, UpdateProfileRequest request) {
        User user = requireActiveUser(userId);

        User userPatch = new User();
        boolean userDirty = false;
        if (StringUtils.hasText(request.getNickname())) {
            userPatch.setNickname(auditProfileText(request.getNickname(), user.getOpenId()));
            userDirty = true;
        }
        if (StringUtils.hasText(request.getAvatar())) {
            if (!Objects.equals(request.getAvatar(), user.getAvatar())) {
                ugcImageRegistry.requireApproved(userId, List.of(request.getAvatar()));
            }
            userPatch.setAvatar(request.getAvatar());
            userDirty = true;
        }
        if (StringUtils.hasText(request.getGender())) {
            userPatch.setGender(request.getGender());
            userDirty = true;
        }
        if (StringUtils.hasText(request.getPhone())) {
            userPatch.setPhone(request.getPhone());
            userDirty = true;
        }
        if (userDirty) {
            userPatch.setId(user.getId());
            userMapper.updateById(userPatch);
        }

        UserProfile profile = selectProfile(userId);
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setCampusSwitchFreeUsed(0);
            applyProfilePatch(profile, request, user.getOpenId());
            userProfileMapper.insert(profile);
        } else {
            applyProfilePatch(profile, request, user.getOpenId());
            userProfileMapper.updateById(profile);
        }
        return getMergedProfile(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SwitchCampusVO switchCampus(Long userId, SwitchCampusRequest request) {
        requireActiveUser(userId);

        Campus campus = campusMapper.selectById(request.getCampusId());
        if (campus == null || Integer.valueOf(0).equals(campus.getEnabled())) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "校区不存在或已停用");
        }

        UserProfile profile = selectProfile(userId);
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setCampusSwitchFreeUsed(0);
            userProfileMapper.insert(profile);
        }
        Long oldCampusId = profile.getCampusId();
        if (Objects.equals(oldCampusId, campus.getId())) {
            return SwitchCampusVO.of(campus.getId(), campus.getSchoolId(), profile.getCampusSwitchFreeUsed(), false, 0);
        }

        // 首次「设置」校区不算切换，不消耗免费额度
        boolean firstTimeSetup = oldCampusId == null;
        boolean charged = false;
        if (!firstTimeSetup) {
            if (Integer.valueOf(1).equals(profile.getCampusSwitchFreeUsed())) {
                // 免费额度已用完 → 跨服务扣积分，失败则整个事务回滚，校区不变
                pointsClient.deduct(userId, CoreConstants.SWITCH_CAMPUS_POINTS_COST,
                        CoreConstants.POINTS_BIZ_CAMPUS_SWITCH, "campus:" + userId + ":" + campus.getId());
                charged = true;
            } else {
                profile.setCampusSwitchFreeUsed(1);
            }
        }

        profile.setCampusId(campus.getId());
        profile.setSchoolId(campus.getSchoolId());
        userProfileMapper.updateById(profile);

        // campusId / campusName 是消费端扣费与通知文案要用的：前者定位积分流水，后者拼「你已切换至 XX 校区」
        eventPublisher.publish(CommonConstants.EVENT_CAMPUS_SWITCHED, DomainEventPublisher.payload(
                "userId", userId,
                "fromCampusId", oldCampusId,
                "toCampusId", campus.getId(),
                "campusId", campus.getId(),
                "campusName", campus.getName(),
                "schoolId", campus.getSchoolId(),
                "pointsCharged", charged));

        return SwitchCampusVO.of(campus.getId(), campus.getSchoolId(), profile.getCampusSwitchFreeUsed(),
                charged, CoreConstants.SWITCH_CAMPUS_POINTS_COST);
    }

    @Override
    public User requireActiveUser(Long userId) {
        if (userId == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }
        if (!CoreConstants.USER_STATUS_ACTIVE.equals(user.getStatus())) {
            throw BizException.of(ResultCode.AUTH_ACCOUNT_DISABLED);
        }
        return user;
    }

    @Override
    public Map<Long, UserBriefVO> briefMap(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> ids = new HashSet<>(userIds);
        ids.remove(null);
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery().in(User::getId, ids));
        return users.stream()
                .map(UserBriefVO::of)
                .collect(Collectors.toMap(UserBriefVO::getUserId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    @Override
    public Set<Long> userIdsByNickname(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return Collections.emptySet();
        }
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .like(User::getNickname, keyword)
                .select(User::getId));
        return users.stream().map(User::getId).collect(Collectors.toSet());
    }

    @Override
    public Long currentCampusId(Long userId) {
        UserProfile profile = selectProfile(userId);
        return profile == null ? null : profile.getCampusId();
    }

    @Override
    public UserLocation locationOf(Long userId) {
        if (userId == null) {
            return UserLocation.EMPTY;
        }
        UserProfile profile = selectProfile(userId);
        return profile == null ? UserLocation.EMPTY
                : new UserLocation(profile.getSchoolId(), profile.getCampusId());
    }

    /* ---------------------------------------------------------------- 管理后台 */

    @Override
    public PageResult<AdminUserVO> adminPage(AdminUserQuery query) {
        Set<Long> profileFilteredIds = null;
        if (query.getSchoolId() != null || query.getCampusId() != null
                || StringUtils.hasText(query.getStudentId())) {
            List<UserProfile> profiles = userProfileMapper.selectList(Wrappers.<UserProfile>lambdaQuery()
                    .eq(query.getSchoolId() != null, UserProfile::getSchoolId, query.getSchoolId())
                    .eq(query.getCampusId() != null, UserProfile::getCampusId, query.getCampusId())
                    .like(StringUtils.hasText(query.getStudentId()), UserProfile::getStudentId, query.getStudentId())
                    .select(UserProfile::getUserId));
            profileFilteredIds = profiles.stream().map(UserProfile::getUserId).collect(Collectors.toSet());
            if (profileFilteredIds.isEmpty()) {
                return PageResult.empty();
            }
        }

        Set<Long> idFilter = profileFilteredIds;
        IPage<User> page = userMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<User>lambdaQuery()
                        .eq(query.getUserId() != null, User::getId, query.getUserId())
                        .in(idFilter != null, User::getId, idFilter == null ? Collections.emptyList() : idFilter)
                        .eq(StringUtils.hasText(query.getStatus()), User::getStatus, query.getStatus())
                        .like(StringUtils.hasText(query.getNickname()), User::getNickname, query.getNickname())
                        .like(StringUtils.hasText(query.getPhone()), User::getPhone, query.getPhone())
                        .and(StringUtils.hasText(query.getKeyword()), w -> w
                                .like(User::getNickname, query.getKeyword())
                                .or().like(User::getPhone, query.getKeyword()))
                        .orderByDesc(User::getId));

        List<User> records = page.getRecords();
        Map<Long, UserProfile> profileMap = profileMapOf(records.stream().map(User::getId).toList());
        List<AdminUserVO> list = records.stream()
                .map(u -> AdminUserVO.of(u, profileMap.get(u.getId())))
                .toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public AdminUserVO adminDetail(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }
        return AdminUserVO.of(user, selectProfile(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO adminCreate(AdminUserCreateRequest request) {
        // 手动建档账号：占位 openId 不参与微信登录，仅作数据补录与管理
        String placeholderOpenId = CoreConstants.SOURCE_ADMIN + "_" + RandomUtil.randomString(24);
        User user = new User();
        user.setOpenId(placeholderOpenId);
        user.setNickname(StringUtils.hasText(request.getNickname())
                ? auditProfileText(request.getNickname(), placeholderOpenId)
                : "匿名校友" + RandomUtil.randomNumbers(4));
        user.setAvatar(request.getAvatar());
        user.setPhone(request.getPhone());
        user.setGender(request.getGender());
        user.setRole(StringUtils.hasText(request.getRole()) ? request.getRole() : CoreConstants.USER_ROLE_USER);
        user.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : CoreConstants.USER_STATUS_ACTIVE);
        user.setSourceSystem(CoreConstants.SOURCE_ADMIN);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 占位 openId 极小概率冲突，换一个重试一次
            user.setOpenId(CoreConstants.SOURCE_ADMIN + "_" + RandomUtil.randomString(24));
            userMapper.insert(user);
        }

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setSchoolId(request.getSchoolId());
        profile.setCampusId(request.getCampusId());
        profile.setCollegeId(request.getCollegeId());
        profile.setMajorId(request.getMajorId());
        profile.setStudentId(request.getStudentId());
        profile.setClassName(request.getClassName());
        profile.setEducation(request.getEducation());
        profile.setEnrollYear(request.getEnrollYear());
        profile.setGrade(request.getGrade());
        profile.setBio(StringUtils.hasText(request.getBio())
                ? auditProfileText(request.getBio(), placeholderOpenId) : null);
        profile.setCampusSwitchFreeUsed(0);
        userProfileMapper.insert(profile);
        log.info("[ADMIN] 新增论坛用户 userId={} nickname={} operator=manual",
                user.getId(), user.getNickname());
        return AdminUserVO.of(user, profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO adminUpdate(Long userId, UpdateProfileRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }

        User userPatch = new User();
        boolean userDirty = false;
        if (StringUtils.hasText(request.getNickname())) {
            userPatch.setNickname(auditProfileText(request.getNickname(), user.getOpenId()));
            userDirty = true;
        }
        if (StringUtils.hasText(request.getAvatar())) {
            // 后台上传链路已做安全检测，直接落库，不做 UGC 注册校验
            userPatch.setAvatar(request.getAvatar());
            userDirty = true;
        }
        if (StringUtils.hasText(request.getGender())) {
            userPatch.setGender(request.getGender());
            userDirty = true;
        }
        if (StringUtils.hasText(request.getPhone())) {
            userPatch.setPhone(request.getPhone());
            userDirty = true;
        }
        if (userDirty) {
            userPatch.setId(userId);
            userMapper.updateById(userPatch);
        }

        UserProfile profile = selectProfile(userId);
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setCampusSwitchFreeUsed(0);
            applyProfilePatch(profile, request, user.getOpenId());
            userProfileMapper.insert(profile);
        } else {
            applyProfilePatch(profile, request, user.getOpenId());
            userProfileMapper.updateById(profile);
        }
        log.info("[ADMIN] 编辑论坛用户 userId={}", userId);
        return AdminUserVO.of(userMapper.selectById(userId), selectProfile(userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminRemove(Long userId, Long operatorId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }
        // 全局逻辑删除配置已接管，deleteById 置 deleted_at
        userMapper.deleteById(userId);
        UserProfile profile = selectProfile(userId);
        if (profile != null) {
            userProfileMapper.deleteById(profile.getId());
        }
        log.info("[ADMIN] 删除论坛用户 userId={} operatorId={}", userId, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateStatus(Long userId, String status, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }
        User patch = new User();
        patch.setId(userId);
        patch.setStatus(status);
        userMapper.updateById(patch);
        log.info("[ADMIN] 用户状态变更 userId={} {} -> {} reason={}", userId, user.getStatus(), status, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateRole(Long operatorId, Long userId, String role, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ResultCode.BIZ_USER_NOT_FOUND);
        }
        if (role.equals(user.getRole())) {
            return; // 幂等：已是目标角色，无需改动
        }
        User patch = new User();
        patch.setId(userId);
        patch.setRole(role);
        userMapper.updateById(patch);
        log.info("[ADMIN] 用户角色变更 userId={} {} -> {} operatorId={} reason={}",
                userId, user.getRole(), role, operatorId, reason);
    }

    /* ---------------------------------------------------------------- 私有 */

    private User selectByOpenId(String openId) {
        return userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getOpenId, openId).last("LIMIT 1"));
    }

    private UserProfile selectProfile(Long userId) {
        return userProfileMapper.selectOne(
                Wrappers.<UserProfile>lambdaQuery().eq(UserProfile::getUserId, userId).last("LIMIT 1"));
    }

    private Map<Long, UserProfile> profileMapOf(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<UserProfile> profiles = userProfileMapper.selectList(
                Wrappers.<UserProfile>lambdaQuery().in(UserProfile::getUserId, userIds));
        return profiles.stream().collect(
                Collectors.toMap(UserProfile::getUserId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    /**
     * 新用户注册：user + user_profile 两行。
     * <p>并发同 code 双插由 {@code uk_open_id} 兜底，捕获后回查即可。
     */
    private User createUser(WxSession session, LoginRequest request) {
        User user = new User();
        user.setOpenId(session.openId());
        user.setUnionId(session.unionId());
        user.setNickname(StringUtils.hasText(request.getNickname())
                ? auditProfileText(request.getNickname(), session.openId())
                : "匿名校友" + RandomUtil.randomNumbers(4));
        user.setAvatar(request.getAvatar());
        user.setRole(CoreConstants.USER_ROLE_USER);
        user.setStatus(CoreConstants.USER_STATUS_ACTIVE);
        user.setSourceSystem(CoreConstants.SOURCE_MINIAPP);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            User existed = selectByOpenId(session.openId());
            if (existed == null) {
                throw e;
            }
            return existed;
        }

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile.setCampusSwitchFreeUsed(0);
        userProfileMapper.insert(profile);
        return user;
    }

    private void applyProfilePatch(UserProfile profile, UpdateProfileRequest request, String openId) {
        if (request.getSchoolId() != null) {
            profile.setSchoolId(request.getSchoolId());
        }
        if (request.getCampusId() != null) {
            profile.setCampusId(request.getCampusId());
        }
        if (request.getCollegeId() != null) {
            profile.setCollegeId(request.getCollegeId());
        }
        if (request.getMajorId() != null) {
            profile.setMajorId(request.getMajorId());
        }
        if (request.getStudentId() != null) {
            profile.setStudentId(request.getStudentId());
        }
        if (request.getClassName() != null) {
            profile.setClassName(request.getClassName());
        }
        if (request.getEducation() != null) {
            profile.setEducation(request.getEducation());
        }
        if (request.getEnrollYear() != null) {
            profile.setEnrollYear(request.getEnrollYear());
        }
        if (request.getGrade() != null) {
            profile.setGrade(request.getGrade());
        }
        if (request.getBio() != null) {
            profile.setBio(auditProfileText(request.getBio(), openId));
        }
    }

    private String auditProfileText(String text, String openId) {
        AuditDecision decision = contentAuditService.audit(text, CoreConstants.FILTER_SCOPE_COMMENT, openId);
        if (decision.blocked() || decision.needReview()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "个人资料内容涉嫌违规");
        }
        return decision.text();
    }
}
