package yunyu.jxforum.digital.push.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.push.client.WxSendResult;
import yunyu.jxforum.digital.push.client.WxSubscribeClient;
import yunyu.jxforum.digital.push.dto.SubscribeLogRequest;
import yunyu.jxforum.digital.push.dto.SubscribeSendRequest;
import yunyu.jxforum.digital.push.dto.SubscribeTemplateSaveRequest;
import yunyu.jxforum.digital.push.entity.SubscribeTemplate;
import yunyu.jxforum.digital.push.entity.UserSubscribeLog;
import yunyu.jxforum.digital.push.mapper.SubscribeTemplateMapper;
import yunyu.jxforum.digital.push.mapper.UserSubscribeLogMapper;
import yunyu.jxforum.digital.push.service.SubscribeService;
import yunyu.jxforum.digital.push.support.PushConstants;
import yunyu.jxforum.digital.push.vo.SubscribeTemplateVO;
import yunyu.jxforum.digital.push.vo.UserSubscribeLogVO;
import yunyu.jxforum.digital.support.client.CoreClient;

/**
 * {@link SubscribeService} 实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscribeServiceImpl implements SubscribeService {

    /** errmsg 落库长度上限（表字段 varchar(256)）。 */
    private static final int ERRMSG_MAX = 250;

    private final SubscribeTemplateMapper templateMapper;
    private final UserSubscribeLogMapper subscribeLogMapper;
    private final WxSubscribeClient wxSubscribeClient;
    private final CoreClient coreClient;
    private final ObjectMapper objectMapper;

    @Override
    public List<SubscribeTemplateVO> enabledTemplates() {
        List<SubscribeTemplate> list = templateMapper.selectList(Wrappers.<SubscribeTemplate>lambdaQuery()
                .eq(SubscribeTemplate::getEnabled, 1)
                .isNull(SubscribeTemplate::getDeletedAt)
                .orderByAsc(SubscribeTemplate::getId));
        return list.stream().map(SubscribeTemplateVO::of).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logAuthorization(Long userId, SubscribeLogRequest request) {
        SubscribeTemplate template = findEnabled(request.getSubType());
        if (template == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "订阅模板不存在或已停用");
        }
        boolean accepted = !Boolean.FALSE.equals(request.getAccepted());
        UserSubscribeLog entity = new UserSubscribeLog();
        entity.setUserId(userId);
        entity.setSubType(template.getSubType());
        entity.setTemplateId(template.getTemplateId());
        entity.setSendStatus(accepted ? PushConstants.SEND_PENDING : PushConstants.SEND_REJECTED);
        entity.setCreatedAt(Instant.now().toEpochMilli());
        subscribeLogMapper.insert(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean send(SubscribeSendRequest request) {
        SubscribeTemplate template = findEnabled(request.getSubType());
        if (template == null) {
            log.warn("[SUBSCRIBE] 模板不存在或已停用 subType={}", request.getSubType());
            return false;
        }

        // 消费最早的一条授权额度：微信是「一次授权一次下发」，没有额度硬发会直接被拒
        UserSubscribeLog quota = subscribeLogMapper.selectOne(Wrappers.<UserSubscribeLog>lambdaQuery()
                .eq(UserSubscribeLog::getUserId, request.getUserId())
                .eq(UserSubscribeLog::getSubType, template.getSubType())
                .eq(UserSubscribeLog::getSendStatus, PushConstants.SEND_PENDING)
                .orderByAsc(UserSubscribeLog::getCreatedAt)
                .last("LIMIT 1"));
        if (quota == null) {
            // 记一条 rejected：运营侧能看到"想发但没额度"的漏发量，而不是悄无声息
            recordRejected(request, template, "用户未授权或订阅额度已用尽");
            return false;
        }

        String openid = StringUtils.hasText(request.getOpenid())
                ? request.getOpenid()
                : coreClient.openIdOf(request.getUserId());
        if (!StringUtils.hasText(openid)) {
            finish(quota, PushConstants.SEND_FAILED, null, "未取到 openid（用户可能已被禁用）", request);
            return false;
        }

        WxSendResult result = wxSubscribeClient.send(openid, template.getTemplateId(), request.getPage(), request.getData());
        if (result.success()) {
            finish(quota, PushConstants.SEND_SUCCESS, 0, "ok", request);
            return true;
        }
        // 结果不确定同样要终结额度：微信可能已经投递，重发会造成用户收到两条
        String errmsg = result.uncertain() ? "[uncertain] " + result.errmsg() : result.errmsg();
        finish(quota, PushConstants.SEND_FAILED, result.errcode(), errmsg, request);
        return false;
    }

    @Override
    public PageResult<SubscribeTemplateVO> adminPageTemplates(int page, int size) {
        Page<SubscribeTemplate> p = templateMapper.selectPage(Page.of(page, size),
                Wrappers.<SubscribeTemplate>lambdaQuery()
                        .isNull(SubscribeTemplate::getDeletedAt)
                        .orderByDesc(SubscribeTemplate::getId));
        return PageResult.of(p.getRecords().stream().map(SubscribeTemplateVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubscribeTemplateVO createTemplate(SubscribeTemplateSaveRequest request) {
        long now = Instant.now().toEpochMilli();
        SubscribeTemplate entity = new SubscribeTemplate();
        entity.setSubType(request.getSubType());
        entity.setTemplateId(request.getTemplateId());
        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        entity.setEnabled(request.getEnabled() == null || request.getEnabled());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try {
            templateMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "订阅类型或模板ID已存在");
        }
        return SubscribeTemplateVO.of(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubscribeTemplateVO updateTemplate(Long id, SubscribeTemplateSaveRequest request) {
        SubscribeTemplate entity = requireTemplate(id);
        entity.setSubType(request.getSubType());
        entity.setTemplateId(request.getTemplateId());
        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        if (request.getEnabled() != null) {
            entity.setEnabled(request.getEnabled());
        }
        entity.setUpdatedAt(Instant.now().toEpochMilli());
        try {
            templateMapper.updateById(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "订阅类型或模板ID已存在");
        }
        return SubscribeTemplateVO.of(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeTemplate(Long id) {
        SubscribeTemplate entity = requireTemplate(id);
        entity.setDeletedAt(Instant.now().toEpochMilli());
        entity.setEnabled(false);
        templateMapper.updateById(entity);
    }

    @Override
    public PageResult<UserSubscribeLogVO> adminPageLogs(Long userId, String subType, String sendStatus,
                                                        int page, int size) {
        Page<UserSubscribeLog> p = subscribeLogMapper.selectPage(Page.of(page, size),
                Wrappers.<UserSubscribeLog>lambdaQuery()
                        .eq(userId != null, UserSubscribeLog::getUserId, userId)
                        .eq(StringUtils.hasText(subType), UserSubscribeLog::getSubType, subType)
                        .eq(StringUtils.hasText(sendStatus), UserSubscribeLog::getSendStatus, sendStatus)
                        .orderByDesc(UserSubscribeLog::getId));
        return PageResult.of(p.getRecords().stream().map(UserSubscribeLogVO::of).toList(), p.getTotal(), page, size);
    }

    /* ---------- 内部 ---------- */

    private SubscribeTemplate findEnabled(String subType) {
        if (!StringUtils.hasText(subType)) {
            return null;
        }
        return templateMapper.selectOne(Wrappers.<SubscribeTemplate>lambdaQuery()
                .eq(SubscribeTemplate::getSubType, subType)
                .eq(SubscribeTemplate::getEnabled, 1)
                .isNull(SubscribeTemplate::getDeletedAt)
                .last("LIMIT 1"));
    }

    private SubscribeTemplate requireTemplate(Long id) {
        SubscribeTemplate entity = id == null ? null : templateMapper.selectById(id);
        if (entity == null || entity.getDeletedAt() != null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "订阅模板不存在");
        }
        return entity;
    }

    private void finish(UserSubscribeLog quota, String status, Integer errcode, String errmsg,
                        SubscribeSendRequest request) {
        quota.setSendStatus(status);
        quota.setErrcode(errcode);
        quota.setErrmsg(truncate(errmsg));
        quota.setPayload(toJson(request.getData()));
        quota.setSentAt(Instant.now().toEpochMilli());
        subscribeLogMapper.updateById(quota);
    }

    private void recordRejected(SubscribeSendRequest request, SubscribeTemplate template, String reason) {
        UserSubscribeLog entity = new UserSubscribeLog();
        entity.setUserId(request.getUserId());
        entity.setSubType(template.getSubType());
        entity.setTemplateId(template.getTemplateId());
        entity.setSendStatus(PushConstants.SEND_REJECTED);
        entity.setErrmsg(truncate(reason));
        entity.setPayload(toJson(request.getData()));
        entity.setCreatedAt(Instant.now().toEpochMilli());
        subscribeLogMapper.insert(entity);
    }

    private String toJson(Object data) {
        if (data == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.debug("payload 序列化失败: {}", e.getMessage());
            return null;
        }
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= ERRMSG_MAX ? text : text.substring(0, ERRMSG_MAX);
    }
}
