package yunyu.jxforum.core.board.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.board.service.BoardService;
import yunyu.jxforum.core.board.vo.BoardVO;

/**
 * 板块（小程序端，只读，游客可访问）。
 * <p>网关映射：{@code /wechatapi/boards} → {@code /api/boards}。
 */
@Tag(name = "04-板块", description = "论坛板块列表")
@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @Operation(summary = "启用中的板块列表")
    @GetMapping
    public R<List<BoardVO>> list() {
        return R.ok(boardService.listEnabled());
    }
}
