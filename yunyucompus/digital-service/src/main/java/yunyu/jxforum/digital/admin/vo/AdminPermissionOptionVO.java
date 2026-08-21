package yunyu.jxforum.digital.admin.vo;

/** 角色编辑页使用的权限目录项。 */
public record AdminPermissionOptionVO(
        String key,
        String name,
        String groupName,
        String description,
        String scope,
        boolean assignable) {
}
