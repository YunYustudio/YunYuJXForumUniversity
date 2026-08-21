package yunyu.jxforum.core.support.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页入参基类，出参统一 {@code PageResult<T>}（{@code {list, total, hasMore}}）。
 * <p>size 上限 100，配合 {@code MybatisPlusConfig} 里 PaginationInnerInterceptor 的 maxLimit=200 双重兜底。
 */
@Data
@Schema(description = "分页入参")
public class PageQuery {

    @Schema(description = "页码，从 1 开始", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private long page = 1;

    @Schema(description = "每页条数，最大 100", defaultValue = "20")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private long size = 20;
}
