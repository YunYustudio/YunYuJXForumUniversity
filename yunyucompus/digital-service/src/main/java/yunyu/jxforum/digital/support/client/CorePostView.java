package yunyu.jxforum.digital.support.client;

/**
 * core-service 返回的帖子推送摘要（digital 侧只读视图）。
 * <p>刻意用 record 而不是实体：digital 不持有 core 表结构，也不允许对它做任何写操作。
 */
public record CorePostView(
        Long id,
        Long boardId,
        Long authorId,
        String authorNickname,
        String authorName,
        Long schoolId,
        Long campusId,
        String title,
        String summary,
        String boardName,
        Integer likeCount,
        Integer commentCount,
        Integer viewCount,
        Long createdAt) {
}
