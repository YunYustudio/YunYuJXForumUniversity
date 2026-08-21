package yunyu.jxforum.digital.guide.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 校园指南内容创建请求（管理后台）。
 */
@Data
public class CampusGuideCreateRequest {

    @NotNull
    private Long schoolId;
    private Long campusId;
    @NotBlank
    private String moduleKey;
    private String title;
    private String summary;
    private String content;
    private String coverUrl;
    private String images;
    private String source;
    private Integer sort = 0;
    private String status = "published";
}
