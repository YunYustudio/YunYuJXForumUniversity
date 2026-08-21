package yunyu.jxforum.core.board.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.board.entity.Board;

/**
 * 板块出参。
 */
@Data
@Schema(description = "板块")
public class BoardVO {

    @Schema(description = "板块ID")
    private Long id;

    @Schema(description = "板块标题")
    private String title;

    @Schema(description = "板块描述")
    private String description;

    @Schema(description = "板块标识key")
    private String boardKey;

    @Schema(description = "图标URL")
    private String icon;

    @Schema(description = "主题色")
    private String color;

    @Schema(description = "封面URL")
    private String cover;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否启用")
    private Integer enabled;

    public static BoardVO of(Board board) {
        BoardVO vo = new BoardVO();
        vo.setId(board.getId());
        vo.setTitle(board.getTitle());
        vo.setDescription(board.getDescription());
        vo.setBoardKey(board.getBoardKey());
        vo.setIcon(board.getIcon());
        vo.setColor(board.getColor());
        vo.setCover(board.getCover());
        vo.setSort(board.getSort());
        vo.setEnabled(board.getEnabled());
        return vo;
    }
}
