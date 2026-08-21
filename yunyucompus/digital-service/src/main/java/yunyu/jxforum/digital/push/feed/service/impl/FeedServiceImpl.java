package yunyu.jxforum.digital.push.feed.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.digital.push.client.PushProperties;
import yunyu.jxforum.digital.push.entity.WecomPushGroupBinding;
import yunyu.jxforum.digital.push.entity.WecomPushLog;
import yunyu.jxforum.digital.push.feed.client.CoreCampusNode;
import yunyu.jxforum.digital.push.feed.client.CorePostDetail;
import yunyu.jxforum.digital.push.feed.client.CoreSchoolTree;
import yunyu.jxforum.digital.support.client.CorePostView;
import yunyu.jxforum.digital.push.feed.dto.FeedGroupSyncReq;
import yunyu.jxforum.digital.push.feed.dto.FeedPushLogReq;
import yunyu.jxforum.digital.push.feed.service.FeedService;
import yunyu.jxforum.digital.push.feed.vo.FeedCampusVO;
import yunyu.jxforum.digital.push.feed.vo.FeedCustomGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedGroupVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPostDetail;
import yunyu.jxforum.digital.push.feed.vo.FeedPostVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPushedGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSchoolListVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSchoolVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSyncResultVO;
import yunyu.jxforum.digital.push.mapper.WecomPushGroupBindingMapper;
import yunyu.jxforum.digital.push.mapper.WecomPushLogMapper;
import yunyu.jxforum.digital.push.support.PushConstants;
import yunyu.jxforum.digital.support.client.CoreClient;

/**
 * {@link FeedService} 实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeedServiceImpl implements FeedService {

    /** 列表最多返回条数，防止桌面助手一次拉太多。 */
    private static final int MAX_LIMIT = 100;
    private static final int DEFAULT_LIMIT = 20;
    /** 某群待推：先多拉一批候选再按学校/校区/水位线/去重过滤。 */
    private static final int CANDIDATE_FACTOR = 4;
    /** 已推送页：先取最近若干流水再按帖子去重。 */
    private static final int PUSHED_LOG_SCAN = 200;
    private static final int TITLE_MAX = 120;
    private static final int ERROR_MAX = 500;

    private final WecomPushGroupBindingMapper bindingMapper;
    private final WecomPushLogMapper pushLogMapper;
    private final CoreClient coreClient;
    private final PushProperties pushProperties;
    private final ObjectMapper objectMapper;

    @Override
    public FeedSchoolListVO schoolList() {
        List<CoreSchoolTree> trees = coreClient.schoolTree();
        List<FeedSchoolVO> schools = trees.stream().map(t -> {
            FeedSchoolVO vo = new FeedSchoolVO();
            vo.setSchoolId(t.id());
            vo.setSchoolName(t.name());
            List<FeedCampusVO> campuses = t.campuses() == null ? List.of()
                    : t.campuses().stream().map(c -> {
                        FeedCampusVO cv = new FeedCampusVO();
                        cv.setCampusId(c.id());
                        cv.setCampusName(c.name());
                        return cv;
                    }).toList();
            vo.setCampuses(campuses);
            return vo;
        }).toList();
        return new FeedSchoolListVO(schools);
    }

    @Override
    public FeedPostDetail postDetail(Long postId) {
        CorePostDetail d = coreClient.postDetail(postId);
        if (d == null) {
            return null;
        }
        return toDetail(d);
    }

    @Override
    public List<FeedPostVO> latest(int limit, String scope) {
        int size = clampLimit(limit);
        // 口径 A：「已推送」= 至少被某群 success/error 推送过，以按群流水表 wecom_push_log 为真源。
        // wecom_pushed 全局标志已废弃，不再作为判断依据。故「未推送」= 已发布帖中剔除已被推过的。
        List<CorePostView> candidates = coreClient.pendingPushPosts(size * CANDIDATE_FACTOR, null);
        if (candidates.isEmpty()) {
            return List.of();
        }
        Set<Long> pushedIds = pushedPostIdsIn(candidates.stream().map(CorePostView::id).toList());
        List<FeedPostVO> result = new ArrayList<>();
        for (CorePostView p : candidates) {
            if (pushedIds.contains(p.id())) {
                continue;
            }
            result.add(toPostVO(p));
            if (result.size() >= size) {
                break;
            }
        }
        return result;
    }

    @Override
    public List<FeedPostVO> latestForChat(String chatId, String channel, Long schoolId, Long campusId, int limit) {
        String ch = resolveChannel(channel);
        WecomPushGroupBinding binding = findBinding(ch, chatId, schoolId, campusId);
        Long waterline = binding == null ? null : binding.getPushFromAt();
        int size = clampLimit(limit);
        List<CorePostView> candidates = coreClient.pendingPushPosts(size * CANDIDATE_FACTOR, waterline);
        List<FeedPostVO> result = new ArrayList<>();
        for (CorePostView p : candidates) {
            if (!Objects.equals(p.schoolId(), schoolId) || !Objects.equals(p.campusId(), campusId)) {
                continue;
            }
            if (waterline != null && p.createdAt() != null && p.createdAt() < waterline) {
                continue;
            }
            if (alreadyPushed(ch, chatId, p.id())) {
                continue;
            }
            result.add(toPostVO(p));
            if (result.size() >= size) {
                break;
            }
        }
        return result;
    }

    @Override
    public FeedCustomGroupsVO customGroups(boolean includeEmpty) {
        List<WecomPushGroupBinding> bindings = bindingMapper.selectList(Wrappers.<WecomPushGroupBinding>lambdaQuery()
                .isNull(WecomPushGroupBinding::getDeletedAt)
                .orderByDesc(WecomPushGroupBinding::getId));
        SchoolNameIndex idx = schoolNameIndex();
        List<FeedGroupVO> groups = bindings.stream()
                .map(b -> toGroupVO(b, idx))
                .toList();
        Long totalPosts = null;
        if (!includeEmpty) {
            // 口径 A：待推总数 = 已发布帖 − 已被任一群推送过的帖（以流水表为反源）
            List<CorePostView> cands = coreClient.pendingPushPosts(MAX_LIMIT, null);
            Set<Long> pushed = pushedPostIdsIn(cands.stream().map(CorePostView::id).toList());
            totalPosts = (long) (cands.size() - pushed.size());
        }
        return new FeedCustomGroupsVO(groups, totalPosts);
    }

    @Override
    public FeedSyncResultVO syncBindings(List<FeedGroupSyncReq> groups) {
        int synced = 0;
        int skipped = 0;
        if (groups == null || groups.isEmpty()) {
            return new FeedSyncResultVO(0, 0);
        }
        long now = Instant.now().toEpochMilli();
        for (FeedGroupSyncReq req : groups) {
            if (req.getSchoolId() == null || req.getCampusId() == null
                    || !StringUtils.hasText(req.getChatId())) {
                skipped++;
                continue;
            }
            String ch = resolveChannel(req.getChannel());
            WecomPushGroupBinding existing = findBinding(ch, req.getChatId(), req.getSchoolId(), req.getCampusId());
            if (existing == null) {
                WecomPushGroupBinding e = new WecomPushGroupBinding();
                e.setChannel(ch);
                e.setChatId(req.getChatId());
                e.setSchoolId(req.getSchoolId());
                e.setCampusId(req.getCampusId());
                e.setEnabled(req.getEnabled() == null || req.getEnabled());
                e.setPushFromAt(req.getPushFromAt() == null ? now : req.getPushFromAt());
                e.setCreatedAt(now);
                e.setUpdatedAt(now);
                bindingMapper.insert(e);
            } else {
                if (req.getEnabled() != null) {
                    existing.setEnabled(req.getEnabled());
                }
                if (req.getPushFromAt() != null) {
                    existing.setPushFromAt(req.getPushFromAt());
                }
                existing.setUpdatedAt(now);
                bindingMapper.updateById(existing);
            }
            synced++;
        }
        return new FeedSyncResultVO(synced, skipped);
    }

    @Override
    public List<FeedPostVO> pushed(int limit) {
        int size = clampLimit(limit);
        List<WecomPushLog> logs = pushLogMapper.selectList(Wrappers.<WecomPushLog>lambdaQuery()
                .eq(WecomPushLog::getChannel, resolveChannel(null))
                .in(WecomPushLog::getStatus, PushConstants.PUSH_SUCCESS, PushConstants.PUSH_ERROR)
                .orderByDesc(WecomPushLog::getId)
                .last("LIMIT " + PUSHED_LOG_SCAN));
        Set<Long> postIds = new LinkedHashSet<>();
        for (WecomPushLog log : logs) {
            if (log.getPostId() != null) {
                postIds.add(log.getPostId());
            }
        }
        List<FeedPostVO> result = new ArrayList<>();
        for (Long postId : postIds) {
            if (result.size() >= size) {
                break;
            }
            CorePostDetail d = coreClient.postDetail(postId);
            if (d != null) {
                result.add(toPostVO(d));
            }
        }
        return result;
    }

    @Override
    public FeedPushedGroupsVO pushedGroups(List<Long> postIds, String channel) {
        String ch = resolveChannel(channel);
        if (postIds == null || postIds.isEmpty()) {
            return new FeedPushedGroupsVO(Map.of());
        }
        List<WecomPushLog> logs = pushLogMapper.selectList(Wrappers.<WecomPushLog>lambdaQuery()
                .eq(WecomPushLog::getChannel, ch)
                .in(WecomPushLog::getPostId, postIds)
                .in(WecomPushLog::getStatus, PushConstants.PUSH_SUCCESS, PushConstants.PUSH_ERROR));
        Map<Long, List<String>> map = new HashMap<>();
        for (WecomPushLog log : logs) {
            if (log.getPostId() == null || !StringUtils.hasText(log.getChatId())) {
                continue;
            }
            map.computeIfAbsent(log.getPostId(), k -> new ArrayList<>()).add(log.getChatId());
        }
        return new FeedPushedGroupsVO(map);
    }

    @Override
    public boolean recordPushLog(FeedPushLogReq req) {
        String ch = resolveChannel(req.getChannel());
        WecomPushLog e = new WecomPushLog();
        e.setChannel(ch);
        e.setPostId(req.getPostId());
        e.setChatId(req.getChatId());
        e.setStatus(normalizeStatus(req.getStatus()));
        e.setTitle(truncate(req.getTitle(), TITLE_MAX));
        e.setErrorMessage(truncate(req.getErrorMessage(), ERROR_MAX));
        e.setCreatedAt(Instant.now().toEpochMilli());
        try {
            pushLogMapper.insert(e);
            return true;
        } catch (Exception ex) {
            log.warn("[FEED] 推送流水写入失败 postId={} chatId={} cause={}", req.getPostId(), req.getChatId(), ex.getMessage());
            return false;
        }
    }

    @Override
    public int markPushed(List<Long> postIds) {
        return coreClient.markPostsPushed(postIds);
    }

    /* ---------- 内部 ---------- */

    private WecomPushGroupBinding findBinding(String channel, String chatId, Long schoolId, Long campusId) {
        if (!StringUtils.hasText(chatId) || schoolId == null || campusId == null) {
            return null;
        }
        return bindingMapper.selectOne(Wrappers.<WecomPushGroupBinding>lambdaQuery()
                .isNull(WecomPushGroupBinding::getDeletedAt)
                .eq(WecomPushGroupBinding::getChannel, channel)
                .eq(WecomPushGroupBinding::getChatId, chatId)
                .eq(WecomPushGroupBinding::getSchoolId, schoolId)
                .eq(WecomPushGroupBinding::getCampusId, campusId));
    }

    private boolean alreadyPushed(String channel, String chatId, Long postId) {
        Long count = pushLogMapper.selectCount(Wrappers.<WecomPushLog>lambdaQuery()
                .eq(WecomPushLog::getChannel, channel)
                .eq(WecomPushLog::getChatId, chatId)
                .eq(WecomPushLog::getPostId, postId)
                .in(WecomPushLog::getStatus, PushConstants.PUSH_SUCCESS, PushConstants.PUSH_ERROR));
        return count != null && count > 0;
    }

    /** 口径 A：「已推送」= 至少被某群 success/error 推送过。返回这些帖的 id 集合，用于反推「未推送」。 */
    private Set<Long> pushedPostIdsIn(List<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Set.of();
        }
        List<WecomPushLog> logs = pushLogMapper.selectList(Wrappers.<WecomPushLog>lambdaQuery()
                .in(WecomPushLog::getPostId, postIds)
                .in(WecomPushLog::getStatus, PushConstants.PUSH_SUCCESS, PushConstants.PUSH_ERROR));
        return logs.stream()
                .map(WecomPushLog::getPostId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private SchoolNameIndex schoolNameIndex() {
        List<CoreSchoolTree> trees = coreClient.schoolTree();
        Map<Long, String> schoolNames = new HashMap<>();
        Map<Long, String> campusNames = new HashMap<>();
        for (CoreSchoolTree t : trees) {
            schoolNames.put(t.id(), t.name());
            if (t.campuses() != null) {
                for (CoreCampusNode c : t.campuses()) {
                    campusNames.put(c.id(), c.name());
                }
            }
        }
        return new SchoolNameIndex(schoolNames, campusNames);
    }

    private FeedGroupVO toGroupVO(WecomPushGroupBinding b, SchoolNameIndex idx) {
        FeedGroupVO vo = new FeedGroupVO();
        vo.setSchoolId(b.getSchoolId());
        vo.setCampusId(b.getCampusId());
        vo.setChatId(b.getChatId());
        vo.setGroupName(b.getChatId());
        vo.setSchoolName(idx.schoolNames().get(b.getSchoolId()));
        vo.setCampusName(idx.campusNames().get(b.getCampusId()));
        vo.setEnabled(Boolean.TRUE.equals(b.getEnabled()));
        vo.setPushFromAt(b.getPushFromAt());
        return vo;
    }

    private FeedPostVO toPostVO(CorePostView p) {
        FeedPostVO vo = new FeedPostVO();
        vo.setId(p.id());
        vo.setTitle(p.title());
        vo.setAuthorName(p.authorName() != null ? p.authorName() : p.authorNickname());
        vo.setCreatedAt(p.createdAt());
        vo.setLikeCount(p.likeCount());
        vo.setCommentCount(p.commentCount());
        vo.setViewCount(p.viewCount());
        vo.setBoardName(p.boardName());
        vo.setSchoolId(p.schoolId());
        vo.setCampusId(p.campusId());
        vo.setContent(p.summary());
        return vo;
    }

    private FeedPostVO toPostVO(CorePostDetail d) {
        FeedPostVO vo = new FeedPostVO();
        vo.setId(d.id());
        vo.setTitle(d.title());
        vo.setAuthorName(d.author() != null ? d.author().nickname() : null);
        vo.setCreatedAt(d.createdAt());
        vo.setLikeCount(d.likeCount());
        vo.setCommentCount(d.commentCount());
        vo.setViewCount(d.viewCount());
        vo.setBoardName(d.boardTitle());
        vo.setSchoolId(d.schoolId());
        vo.setCampusId(d.campusId());
        vo.setContent(d.content());
        return vo;
    }

    private FeedPostDetail toDetail(CorePostDetail d) {
        FeedPostDetail vo = new FeedPostDetail();
        vo.setId(d.id());
        vo.setTitle(d.title());
        vo.setAuthorName(d.author() != null ? d.author().nickname() : null);
        vo.setCreatedAt(d.createdAt());
        vo.setLikeCount(d.likeCount());
        vo.setCommentCount(d.commentCount());
        vo.setViewCount(d.viewCount());
        vo.setBoardName(d.boardTitle());
        vo.setSchoolId(d.schoolId());
        vo.setCampusId(d.campusId());
        vo.setContent(d.content());
        return vo;
    }

    private String resolveChannel(String channel) {
        return StringUtils.hasText(channel) ? channel : pushProperties.getChannel();
    }

    private String normalizeStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return PushConstants.PUSH_FAILED;
        }
        return switch (status) {
            case PushConstants.PUSH_SUCCESS -> PushConstants.PUSH_SUCCESS;
            case PushConstants.PUSH_ERROR -> PushConstants.PUSH_ERROR;
            case "uncertain" -> PushConstants.PUSH_ERROR;
            default -> PushConstants.PUSH_FAILED;
        };
    }

    private int clampLimit(Integer limit) {
        int size = limit == null || limit <= 0 ? DEFAULT_LIMIT : limit;
        return Math.min(size, MAX_LIMIT);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }

    /** 学校/校区名称索引（同一次请求内构建，避免 N 次远程调用）。 */
    private record SchoolNameIndex(Map<Long, String> schoolNames, Map<Long, String> campusNames) {
    }
}
