package yunyu.jxforum.digital.push.feed.client;

/**
 * core 帖子完整详情（digital 只读视图，避免直接依赖 core 的 PostDetailVO）。
 * <p>字段命名对齐 core 的 {@code PostDetailVO} JSON 形态，便于 {@code ObjectMapper.convertValue} 直接映射。
 */
public record CorePostDetail(
        Long id,
        Long boardId,
        String boardTitle,
        Long authorId,
        CoreAuthorBrief author,
        Long schoolId,
        Long campusId,
        String title,
        String content,
        Integer likeCount,
        Integer commentCount,
        Integer viewCount,
        Long createdAt) {
}
