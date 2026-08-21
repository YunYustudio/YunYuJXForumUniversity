package yunyu.jxforum.core.support.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.support.auth.UploadRateLimit;
import yunyu.jxforum.core.support.service.UploadService;
import yunyu.jxforum.core.support.service.UploadService.UploadResult;

/** Admin asset upload using the same validation, naming and storage pipeline as UGC. */
@Tag(name = "A01-后台文件上传", description = "后台图片统一上传")
@RestController
@RequestMapping("/api/admin/upload")
@RequiredArgsConstructor
public class AdminFileUploadController {

    private final UploadService uploadService;

    @Operation(summary = "上传后台图片", description = "复用全局上传规则，不执行 UGC 微信内容检测")
    @UploadRateLimit
    @PostMapping("/image")
    public R<UploadResult> uploadImage(@RequestParam("file") MultipartFile file) {
        return R.ok(uploadService.uploadAdminImage(file));
    }
}
