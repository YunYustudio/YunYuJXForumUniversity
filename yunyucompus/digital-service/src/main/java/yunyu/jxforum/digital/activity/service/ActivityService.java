package yunyu.jxforum.digital.activity.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.activity.dto.ActivityCreateRequest;
import yunyu.jxforum.digital.activity.dto.ActivityUpdateRequest;
import yunyu.jxforum.digital.activity.vo.ActivityParticipantVO;
import yunyu.jxforum.digital.activity.vo.ActivityVO;

/**
 * 活动服务：列表 / 详情 / 报名（原子自增防超额）/ 管理 CRUD。
 */
public interface ActivityService {

    /** 用户端活动列表（已发布/进行中）。 */
    PageResult<ActivityVO> list(Long schoolId, String status, int page, int size);

    /** 活动详情。 */
    ActivityVO detail(Long id);

    /** 报名（原子自增 current_participants，超额拒绝；发参与奖励）。 */
    ActivityParticipantVO join(Long userId, Long activityId);

    /** 我报名的活动（按报名时间倒序；含已结束），需登录。 */
    PageResult<ActivityVO> mine(Long userId, int page, int size);

    /**
     * 状态自动推进（定时任务入口）：draft → published → ongoing → ended。
     * <p>{@code cancelled} 是运营的人工终态，任何情况下不被机器改写；
     * {@code draft} 仅在运营已置 {@code enabled=1}（排期就绪）时才会被推到 published，
     * 否则未完稿的草稿会被定时任务直接推到用户面前。
     *
     * @return 本轮变更的活动数
     */
    int advanceStatus();

    /* ---------- 管理后台 ---------- */

    PageResult<ActivityVO> adminPage(int page, int size, String keyword, Long id);

    ActivityVO create(ActivityCreateRequest request);

    ActivityVO update(Long id, ActivityUpdateRequest request);

    void remove(Long id);
}
