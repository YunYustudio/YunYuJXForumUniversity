package yunyu.jxforum.digital.notification.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.notification.dto.BroadcastCreateRequest;
import yunyu.jxforum.digital.notification.dto.BroadcastUpdateRequest;
import yunyu.jxforum.digital.notification.vo.BroadcastVO;

public interface BroadcastService {

    /** 后台分页列表（排除逻辑删除；enabled 为空表示全部）。 */
    PageResult<BroadcastVO> adminPage(int page, int size, Integer enabled);

    /** 新建公告，operatorId 为操作管理员。 */
    BroadcastVO create(BroadcastCreateRequest request, Long operatorId);

    /** 编辑公告（全字段可选）。 */
    BroadcastVO update(Long id, BroadcastUpdateRequest request);

    /** 软删除公告。 */
    void remove(Long id);

    /** 启用 / 停用。 */
    BroadcastVO setEnabled(Long id, boolean enabled);

    /** 小程序端可见公告：仅启用 + 未删除，按当前用户学校/校区过滤（全局公告全人可见）。 */
    PageResult<BroadcastVO> visibleList(Long schoolId, Long campusId, int page, int size);
}
