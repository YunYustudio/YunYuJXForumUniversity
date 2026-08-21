package yunyu.jxforum.digital.push.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.push.dto.WecomGroupBindingSaveRequest;
import yunyu.jxforum.digital.push.dto.WecomPushRequest;
import yunyu.jxforum.digital.push.vo.WecomGroupBindingVO;
import yunyu.jxforum.digital.push.vo.WecomPushLogVO;

/**
 * 企业微信群推送服务。
 * <p>三道闸门保证"不刷屏"：
 * <ol>
 *   <li>群绑定水位线 {@code push_from_at} —— 新绑的群不会被历史帖淹没；</li>
 *   <li>{@code wecom_push_log} 去重 —— 同 channel+chat+post 已 success/error 不再发；</li>
 *   <li>单轮 {@code scanBatchSize} 上限 —— 积压再多也只慢慢放。</li>
 * </ol>
 */
public interface WecomPushService {

    /**
     * 扫描 core 待推帖子并推送（定时任务入口）。
     *
     * @return 本轮实际发出的消息条数（一帖多群算多条）
     */
    int scanAndPush();

    /** 指定帖子推送（内部接口 / 后台补推）。 */
    int push(WecomPushRequest request);

    /* ---------- 管理后台：群绑定 ---------- */

    PageResult<WecomGroupBindingVO> adminPageBindings(String chatId, Long schoolId, int page, int size);

    WecomGroupBindingVO createBinding(WecomGroupBindingSaveRequest request);

    WecomGroupBindingVO updateBinding(Long id, WecomGroupBindingSaveRequest request);

    void removeBinding(Long id);

    /* ---------- 管理后台：推送日志 ---------- */

    PageResult<WecomPushLogVO> adminPageLogs(Long postId, String status, int page, int size);
}
