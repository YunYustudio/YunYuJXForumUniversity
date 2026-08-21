package yunyu.jxforum.core.board.controller;

import java.util.List;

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
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.board.dto.BoardSaveRequest;
import yunyu.jxforum.core.board.service.BoardService;
import yunyu.jxforum.core.board.vo.BoardVO;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 板块维护（管理后台）。
 * <p>网关映射：{@code /adminapi/boards/**} → {@code /api/admin/boards/**}。
 */
@Tag(name = "A04-板块维护", description = "后台维护论坛板块")
@RestController
@RequestMapping("/api/admin/boards")
@RequiredArgsConstructor
public class AdminBoardController {

    private final BoardService boardService;

    @Operation(summary = "板块列表（含停用）")
    @RequirePermission("config:view")
    @GetMapping
    public R<List<BoardVO>> list() {
        return R.ok(boardService.listAll());
    }

    @Operation(summary = "新增板块")
    @RequirePermission("config:edit")
    @PostMapping
    public R<Long> create(@Valid @RequestBody BoardSaveRequest request) {
        return R.ok(boardService.create(request));
    }

    @Operation(summary = "修改板块")
    @RequirePermission("config:edit")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody BoardSaveRequest request) {
        boardService.update(id, request);
        return R.ok();
    }

    @Operation(summary = "删除板块", description = "软删除，历史帖子保留 board_id")
    @RequirePermission("config:edit")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        boardService.delete(id);
        return R.ok();
    }
}
