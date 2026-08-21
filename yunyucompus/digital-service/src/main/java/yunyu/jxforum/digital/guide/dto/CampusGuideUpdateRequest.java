package yunyu.jxforum.digital.guide.dto;

import lombok.Data;

/**
 * 校园指南内容更新请求（管理后台，全字段可选）。
 */
@Data
public class CampusGuideUpdateRequest {

    private Long schoolId;
    private Long campusId;
    private String moduleKey;
    private String title;
    private String summary;
    private String content;
    private String coverUrl;
    private String images;
    private String source;
    private Integer sort;
    private String status;
}
