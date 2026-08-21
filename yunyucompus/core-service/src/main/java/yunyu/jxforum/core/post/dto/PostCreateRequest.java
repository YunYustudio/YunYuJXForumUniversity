package yunyu.jxforum.core.post.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发帖入参。
 * <p>学校/校区不由前端指定，服务端取当前用户资料回填，避免用户越校区发帖。
 */
@Data
@Schema(description = "发帖入参")
public class PostCreateRequest {

    @Schema(description = "板块ID，可空表示未分类")
    private Long boardId;

    @Schema(description = "标题", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "标题不能为空")
    @Size(max = 128, message = "标题最多 128 字")
    private String title;

    @Schema(description = "正文")
    @Size(max = 5000, message = "正文最多 5000 字")
    private String content;

    @Schema(description = "图片URL列表，最多 9 张")
    @Size(max = 9, message = "最多上传 9 张图片")
    private List<@Size(max = 256, message = "图片地址过长") String> images;

    @Schema(description = "联系方式类型：qq/wechat/phone/custom")
    @Size(max = 20, message = "联系方式类型过长")
    private String contactType;

    @Schema(description = "联系方式内容")
    @Size(max = 128, message = "联系方式最多 128 字")
    private String contactValue;
}
