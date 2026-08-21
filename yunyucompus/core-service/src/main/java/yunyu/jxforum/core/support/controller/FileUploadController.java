package yunyu.jxforum.core.support.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.UploadRateLimit;
import yunyu.jxforum.core.support.service.UploadService;
import yunyu.jxforum.core.support.service.UploadService.UploadResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 文件上传（C 端）。网关映射：{@code /wechatapi/upload/**} → {@code /api/upload/**}。
 * <p>用于头像、帖子图片、跑腿完成凭证等文件上传。
 */
@Tag(name = "S01-文件上传", description = "图片/文件上传")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FileUploadController {

    private final UploadService uploadService;

    @Operation(summary = "单文件上传", description = "支持 jpeg/png/gif/webp，最大 5MB")
    @UploadRateLimit
    @PostMapping("/upload")
    public R<UploadResult> upload(@CurrentUserId Long userId,
                                  @RequestParam("file") MultipartFile file) {
        return R.ok(uploadService.uploadImage(userId, file));
    }

    @Operation(summary = "批量上传", description = "最多 9 张，单张限制同单文件上传")
    @UploadRateLimit
    @PostMapping("/upload/batch")
    public R<List<UploadResult>> uploadBatch(@CurrentUserId Long userId,
                                             @RequestParam("files") MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "文件不能为空");
        }
        if (files.length > 9) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "最多上传 9 个文件");
        }

        List<UploadResult> result = new ArrayList<>(files.length);
        try {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) result.add(uploadService.uploadImage(userId, file));
            }
        } catch (RuntimeException e) {
            result.forEach(item -> uploadService.deleteQuietly(item.url()));
            throw e;
        }
        return R.ok(result);
    }

}
