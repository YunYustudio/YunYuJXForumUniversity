package yunyu.jxforum.digital.banner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 轮播图创建请求（管理后台）。
 */
@Data
public class BannerCreateRequest {

    @NotBlank
    private String title;
    @NotBlank
    private String imageUrl;
    private String linkUrl;
    /** 跳转类型：none/page/post/external。 */
    private String linkType;
    private Integer sort = 0;
    @NotNull
    private Boolean enabled = true;
}