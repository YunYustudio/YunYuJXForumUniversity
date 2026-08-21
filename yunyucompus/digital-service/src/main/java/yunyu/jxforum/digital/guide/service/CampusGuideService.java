package yunyu.jxforum.digital.guide.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.guide.dto.CampusGuideCreateRequest;
import yunyu.jxforum.digital.guide.dto.CampusGuideUpdateRequest;
import yunyu.jxforum.digital.guide.vo.CampusGuideVO;

/**
 * 校园指南服务：用户端按模块查询（Redis 缓存）+ 管理 CRUD。
 */
public interface CampusGuideService {

    /** 用户端指南内容（status=published）。 */
    PageResult<CampusGuideVO> list(Long schoolId, Long campusId, String moduleKey, int page, int size);

    /** 详情。 */
    CampusGuideVO detail(Long id);

    /* ---------- 管理后台 ---------- */

    PageResult<CampusGuideVO> adminPage(int page, int size);

    CampusGuideVO create(CampusGuideCreateRequest request);

    CampusGuideVO update(Long id, CampusGuideUpdateRequest request);

    void remove(Long id);
}
