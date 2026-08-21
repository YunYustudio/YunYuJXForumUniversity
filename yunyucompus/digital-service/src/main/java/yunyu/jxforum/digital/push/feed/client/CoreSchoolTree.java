package yunyu.jxforum.digital.push.feed.client;

import java.util.List;

/**
 * core 学校四层树（digital 只读视图，避免直接依赖 core 的 SchoolTreeVO）。
 */
public record CoreSchoolTree(
        Long id,
        String name,
        List<CoreCampusNode> campuses) {
}
