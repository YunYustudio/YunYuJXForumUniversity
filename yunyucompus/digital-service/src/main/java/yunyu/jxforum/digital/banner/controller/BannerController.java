package yunyu.jxforum.digital.banner.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.banner.service.BannerService;
import yunyu.jxforum.digital.banner.vo.BannerVO;

/**
 * 首页运营轮播图（用户端，小程序）。网关：{@code /wechatapi/banner/**} → {@code /api/banner/**}。
 * <p>无启用项时返回空数组，首页据此整层隐藏轮播。
 */
@Tag(name = "P14-首页轮播图", description = "启用中的首页运营轮播图")
@RestController
@RequestMapping("/api/banner")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    @Operation(summary = "轮播图列表")
    @GetMapping
    public R<List<BannerVO>> list() {
        return R.ok(bannerService.list());
    }
}