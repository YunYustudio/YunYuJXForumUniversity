package yunyu.jxforum.digital.banner.service;

import java.util.List;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.banner.dto.BannerCreateRequest;
import yunyu.jxforum.digital.banner.dto.BannerUpdateRequest;
import yunyu.jxforum.digital.banner.vo.BannerVO;

/**
 * 轮播图服务：用户端启用项列表（Redis 缓存）+ 管理 CRUD。
 */
public interface BannerService {

    /** 用户端轮播图（enabled 且未删除，按 sort 降序）。 */
    List<BannerVO> list();

    /* ---------- 管理后台 ---------- */

    PageResult<BannerVO> adminPage(int page, int size);

    BannerVO create(BannerCreateRequest request);

    BannerVO update(Long id, BannerUpdateRequest request);

    void remove(Long id);
}