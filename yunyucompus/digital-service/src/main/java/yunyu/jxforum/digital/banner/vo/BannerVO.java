package yunyu.jxforum.digital.banner.vo;

import lombok.Data;

import yunyu.jxforum.digital.banner.entity.Banner;

/**
 * 轮播图视图。
 */
@Data
public class BannerVO {

    private Long id;
    private String title;
    private String imageUrl;
    private String linkUrl;
    /** 跳转类型：none/page/post/external。 */
    private String linkType;
    private Integer sort;
    private Boolean enabled;

    public static BannerVO of(Banner b) {
        if (b == null) {
            return null;
        }
        BannerVO vo = new BannerVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setImageUrl(b.getImageUrl());
        vo.setLinkUrl(b.getLinkUrl());
        vo.setLinkType(b.getLinkType());
        vo.setSort(b.getSort());
        vo.setEnabled(b.getEnabled());
        return vo;
    }
}