package yunyu.jxforum.core.content.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.content.dto.FilterRuleQuery;
import yunyu.jxforum.core.content.dto.FilterRuleSaveRequest;
import yunyu.jxforum.core.content.service.ContentFilterRuleService;
import yunyu.jxforum.core.content.vo.FilterRuleVO;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 内容过滤规则维护（管理后台）。
 * <p>网关映射：{@code /adminapi/content-filter/**} → {@code /api/admin/content-filter/**}。
 */
@Tag(name = "A03-内容过滤规则", description = "UGC 关键词/正则过滤规则维护")
@RestController
@RequestMapping("/api/admin/content-filter")
@RequiredArgsConstructor
public class AdminContentFilterController {

    private final ContentFilterRuleService contentFilterRuleService;

    @Operation(summary = "规则分页")
    @RequirePermission("config:view")
    @GetMapping
    public R<PageResult<FilterRuleVO>> page(@Valid FilterRuleQuery query) {
        return R.ok(contentFilterRuleService.page(query));
    }

    @Operation(summary = "新增规则")
    @RequirePermission("config:edit")
    @PostMapping
    public R<Long> create(@Valid @RequestBody FilterRuleSaveRequest request) {
        return R.ok(contentFilterRuleService.create(request));
    }

    @Operation(summary = "修改规则")
    @RequirePermission("config:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody FilterRuleSaveRequest request) {
        contentFilterRuleService.update(id, request);
        return R.ok();
    }

    @Operation(summary = "删除规则")
    @RequirePermission("config:edit")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        contentFilterRuleService.delete(id);
        return R.ok();
    }

    @Operation(summary = "刷新规则缓存")
    @RequirePermission("config:view")
    @PostMapping("/refresh")
    public R<Void> refresh() {
        contentFilterRuleService.refresh();
        return R.ok();
    }
}
