package yunyu.jxforum.digital.banner.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.banner.dto.BannerCreateRequest;
import yunyu.jxforum.digital.banner.dto.BannerUpdateRequest;
import yunyu.jxforum.digital.banner.service.BannerService;
import yunyu.jxforum.digital.banner.vo.BannerVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 轮播图管理（管理后台）。网关：{@code /adminapi/banner/**} → {@code /api/admin/banner/**}。
 */
@Tag(name = "A14-轮播图管理", description = "首页运营轮播图 CRUD")
@RestController
@RequestMapping("/api/admin/banner")
@Validated
@RequiredArgsConstructor
public class AdminBannerController {

    private final BannerService bannerService;

    @Operation(summary = "轮播图列表")
    @RequirePermission("banner:list")
    @GetMapping
    public R<PageResult<BannerVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                        @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(bannerService.adminPage(page, size));
    }

    @Operation(summary = "新建轮播图")
    @OperationLog(module = "banner", action = "create", value = "新建轮播图")
    @RequirePermission("banner:edit")
    @PostMapping
    public R<BannerVO> create(@Valid @RequestBody BannerCreateRequest request) {
        return R.ok(bannerService.create(request));
    }

    @Operation(summary = "编辑轮播图")
    @OperationLog(module = "banner", action = "update", value = "编辑轮播图")
    @RequirePermission("banner:edit")
    @PutMapping("/{id}")
    public R<BannerVO> update(@PathVariable Long id, @Valid @RequestBody BannerUpdateRequest request) {
        return R.ok(bannerService.update(id, request));
    }

    @Operation(summary = "删除轮播图（软删）")
    @OperationLog(module = "banner", action = "delete", value = "删除轮播图")
    @RequirePermission("banner:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        bannerService.remove(id);
        return R.ok();
    }
}