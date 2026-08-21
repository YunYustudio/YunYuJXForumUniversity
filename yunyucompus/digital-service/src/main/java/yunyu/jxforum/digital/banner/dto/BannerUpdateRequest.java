package yunyu.jxforum.digital.banner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 轮播图更新请求（管理后台，全字段更新）。
 */
@Data
public class BannerUpdateRequest {

    @NotBlank
    private String title;
    @NotBlank
    private String imageUrl;
    private String linkUrl;
    /** 跳转类型：none/page/post/external。 */
    private String linkType;
    @NotNull
    private Integer sort;
    @NotNull
    private Boolean enabled;
}