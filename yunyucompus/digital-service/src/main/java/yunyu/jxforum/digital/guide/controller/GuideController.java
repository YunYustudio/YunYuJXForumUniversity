package yunyu.jxforum.digital.guide.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.guide.service.CampusGuideService;
import yunyu.jxforum.digital.guide.vo.CampusGuideVO;

/**
 * 校园指南（用户端，小程序）。网关：{@code /wechatapi/guide/**} → {@code /api/guide/**}。
 */
@Tag(name = "P06-校园指南", description = "按学校/校区/模块查询指南内容")
@RestController
@RequestMapping("/api/guide")
@RequiredArgsConstructor
public class GuideController {

    private final CampusGuideService guideService;

    @Operation(summary = "指南内容")
    @GetMapping
    public R<PageResult<CampusGuideVO>> list(@RequestParam(required = false) Long schoolId,
                                             @RequestParam(required = false) Long campusId,
                                             @RequestParam(required = false) String module,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return R.ok(guideService.list(schoolId, campusId, module, page, size));
    }
}
