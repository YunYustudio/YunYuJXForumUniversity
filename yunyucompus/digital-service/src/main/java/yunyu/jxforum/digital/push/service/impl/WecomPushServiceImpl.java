package yunyu.jxforum.digital.push.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import yunyu.jxforum.digital.push.client.PushProperties;
import yunyu.jxforum.digital.push.client.WecomPusherClient;
import yunyu.jxforum.digital.push.client.WxSendResult;
import yunyu.jxforum.digital.push.dto.WecomGroupBindingSaveRequest;
import yunyu.jxforum.digital.push.dto.WecomPushRequest;
import yunyu.jxforum.digital.push.entity.WecomPushGroupBinding;
import yunyu.jxforum.digital.push.entity.WecomPushLog;
import yunyu.jxforum.digital.push.mapper.WecomPushGroupBindingMapper;
import yunyu.jxforum.digital.push.mapper.WecomPushLogMapper;
import yunyu.jxforum.digital.push.service.WecomPushService;
import yunyu.jxforum.digital.push.support.PushConstants;
import yunyu.jxforum.digital.push.vo.WecomGroupBindingVO;
import yunyu.jxforum.digital.push.vo.WecomPushLogVO;
import yunyu.jxforum.digital.support.client.CoreClient;
import yunyu.jxforum.digital.support.client.CorePostView;

/**
 * {@link WecomPushService} 实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WecomPushServiceImpl implements WecomPushService {

    /** 标题落库长度上限（表字段 varchar(128)）。 */
    private static final int TITLE_MAX = 120;
    /** 错误信息落库长度上限（表字段 varchar(512)）。 */
    private static final int ERROR_MAX = 500;

    private final WecomPushGroupBindingMapper bindingMapper;
    private final WecomPushLogMapper pushLogMapper;
    private final WecomPusherClient wecomPusherClient;
    private final CoreClient coreClient;
    private final PushProperties pushProperties;
    private final ObjectMapper objectMapper;

    @Override
    public int scanAndPush() {
        List<CorePostView> posts = coreClient.pendingPushPosts(pushProperties.getScanBatchSize(), null);
        if (posts.isEmpty()) {
            return 0;
        }
        int sent = 0;
        Set<Long> handled = new LinkedHashSet<>();
        for (CorePostView post : posts) {
            try {
                sent += pushToBindings(post, null, false);
            } catch (Exception e) {
                log.warn("[WECOM] 帖子推送异常 postId={} cause={}", post.id(), e.getMessage());
            }
            // 无论有没有匹配到群，都算"已处理"：否则没有绑定群的学校会让每一轮扫描都白跑
            handled.add(post.id());
        }
        coreClient.markPostsPushed(handled);
        log.info("[WECOM] 本轮扫描 posts={} 发出消息={}", posts.size(), sent);
        return sent;
    }

    @Override
    public int push(WecomPushRequest request) {
        CorePostView post = coreClient.postPushDetail(request.getPostId());
        if (post == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "帖子不存在或已删除");
        }
        int sent = pushToBindings(post, request.getChatId(), Boolean.TRUE.equals(request.getForce()));
        coreClient.markPostsPushed(List.of(post.id()));
        return sent;
    }

    @Override
    public PageResult<WecomGroupBindingVO> adminPageBindings(String chatId, Long schoolId, int page, int size) {
        Page<WecomPushGroupBinding> p = bindingMapper.selectPage(Page.of(page, size),
                Wrappers.<WecomPushGroupBinding>lambdaQuery()
                        .isNull(WecomPushGroupBinding::getDeletedAt)
                        .like(StringUtils.hasText(chatId), WecomPushGroupBinding::getChatId, chatId)
                        .eq(schoolId != null, WecomPushGroupBinding::getSchoolId, schoolId)
                        .orderByDesc(WecomPushGroupBinding::getId));
        return PageResult.of(p.getRecords().stream().map(WecomGroupBindingVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WecomGroupBindingVO createBinding(WecomGroupBindingSaveRequest request) {
        long now = Instant.now().toEpochMilli();
        WecomPushGroupBinding entity = new WecomPushGroupBinding();
        entity.setChannel(StringUtils.hasText(request.getChannel()) ? request.getChannel() : pushProperties.getChannel());
        entity.setChatId(request.getChatId());
        entity.setSchoolId(request.getSchoolId());
        entity.setCampusId(request.getCampusId());
        entity.setEnabled(request.getEnabled() == null || request.getEnabled());
        // 不传水位线就以"此刻"为准：新绑的群只收后续新帖，不会被历史帖刷屏
        entity.setPushFromAt(request.getPushFromAt() == null ? now : request.getPushFromAt());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        try {
            bindingMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "该群在此学校/校区下已绑定");
        }
        return WecomGroupBindingVO.of(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WecomGroupBindingVO updateBinding(Long id, WecomGroupBindingSaveRequest request) {
        WecomPushGroupBinding entity = requireBinding(id);
        if (StringUtils.hasText(request.getChannel())) {
            entity.setChannel(request.getChannel());
        }
        entity.setChatId(request.getChatId());
        entity.setSchoolId(request.getSchoolId());
        entity.setCampusId(request.getCampusId());
        if (request.getEnabled() != null) {
            entity.setEnabled(request.getEnabled());
        }
        if (request.getPushFromAt() != null) {
            entity.setPushFromAt(request.getPushFromAt());
        }
        entity.setUpdatedAt(Instant.now().toEpochMilli());
        try {
            bindingMapper.updateById(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "该群在此学校/校区下已绑定");
        }
        return WecomGroupBindingVO.of(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeBinding(Long id) {
        WecomPushGroupBinding entity = requireBinding(id);
        entity.setDeletedAt(Instant.now().toEpochMilli());
        entity.setEnabled(false);
        bindingMapper.updateById(entity);
    }

    @Override
    public PageResult<WecomPushLogVO> adminPageLogs(Long postId, String status, int page, int size) {
        Page<WecomPushLog> p = pushLogMapper.selectPage(Page.of(page, size),
                Wrappers.<WecomPushLog>lambdaQuery()
                        .eq(postId != null, WecomPushLog::getPostId, postId)
                        .eq(StringUtils.hasText(status), WecomPushLog::getStatus, status)
                        .orderByDesc(WecomPushLog::getId));
        return PageResult.of(p.getRecords().stream().map(WecomPushLogVO::of).toList(), p.getTotal(), page, size);
    }

    /* ---------- 内部 ---------- */

    /**
     * 把一篇帖子推给所有命中的群。
     *
     * @param chatId 非空时只推该群（后台补推）
     * @param force  忽略去重强推
     * @return 实际发出的条数
     */
    private int pushToBindings(CorePostView post, String chatId, boolean force) {
        List<WecomPushGroupBinding> bindings = bindingMapper.selectList(
                Wrappers.<WecomPushGroupBinding>lambdaQuery()
                        .isNull(WecomPushGroupBinding::getDeletedAt)
                        .eq(WecomPushGroupBinding::getEnabled, 1)
                        .eq(WecomPushGroupBinding::getSchoolId, post.schoolId())
                        .eq(WecomPushGroupBinding::getCampusId, post.campusId())
                        .eq(StringUtils.hasText(chatId), WecomPushGroupBinding::getChatId, chatId)
                        // 水位线：帖子必须晚于群绑定时间
                        .le(WecomPushGroupBinding::getPushFromAt, post.createdAt() == null
                                ? Instant.now().toEpochMilli() : post.createdAt()));
        if (bindings.isEmpty()) {
            return 0;
        }
        String content = renderContent(post);
        int sent = 0;
        for (WecomPushGroupBinding binding : bindings) {
            if (!force && alreadyPushed(binding, post.id())) {
                continue;
            }
            WxSendResult result = wecomPusherClient.send(binding.getChatId(), content);
            writeLog(binding, post, content, result);
            if (result.success()) {
                sent++;
            }
        }
        return sent;
    }

    /**
     * 已成功或结果不确定都视为"已发过"。
     * <p>只有明确 failed 才允许下一轮重试——把"发成功却记成失败"的代价压到最低，宁可漏推不可刷屏。
     */
    private boolean alreadyPushed(WecomPushGroupBinding binding, Long postId) {
        Long count = pushLogMapper.selectCount(Wrappers.<WecomPushLog>lambdaQuery()
                .eq(WecomPushLog::getChannel, binding.getChannel())
                .eq(WecomPushLog::getChatId, binding.getChatId())
                .eq(WecomPushLog::getPostId, postId)
                .in(WecomPushLog::getStatus, PushConstants.PUSH_SUCCESS, PushConstants.PUSH_ERROR));
        return count != null && count > 0;
    }

    private void writeLog(WecomPushGroupBinding binding, CorePostView post, String content, WxSendResult result) {
        WecomPushLog entity = new WecomPushLog();
        entity.setChannel(binding.getChannel());
        entity.setStatus(result.success() ? PushConstants.PUSH_SUCCESS
                : result.uncertain() ? PushConstants.PUSH_ERROR : PushConstants.PUSH_FAILED);
        entity.setPostId(post.id());
        entity.setChatId(binding.getChatId());
        entity.setTitle(truncate(post.title(), TITLE_MAX));
        entity.setErrorMessage(result.success() ? null : truncate(result.errmsg(), ERROR_MAX));
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("chatId", binding.getChatId());
        request.put("content", content);
        entity.setRequestData(toJson(request));
        entity.setResponseData(result.raw() == null ? null : toJson(Map.of("raw", result.raw())));
        entity.setCreatedAt(Instant.now().toEpochMilli());
        try {
            pushLogMapper.insert(entity);
        } catch (Exception e) {
            // 流水写失败不能影响后续群的推送
            log.warn("[WECOM] 推送流水写入失败 postId={} chatId={} cause={}", post.id(), binding.getChatId(), e.getMessage());
        }
    }

    private String renderContent(CorePostView post) {
        List<String> lines = new ArrayList<>();
        lines.add("【蕴宇校园圈】" + (StringUtils.hasText(post.title()) ? post.title() : "新帖子"));
        if (StringUtils.hasText(post.authorNickname())) {
            lines.add("作者：" + post.authorNickname());
        }
        if (StringUtils.hasText(post.summary())) {
            lines.add(post.summary());
        }
        lines.add("帖子ID：" + post.id());
        return String.join("\n", lines);
    }

    private WecomPushGroupBinding requireBinding(Long id) {
        WecomPushGroupBinding entity = id == null ? null : bindingMapper.selectById(id);
        if (entity == null || entity.getDeletedAt() != null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "群绑定不存在");
        }
        return entity;
    }

    private String toJson(Object data) {
        if (data == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return null;
        }
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
