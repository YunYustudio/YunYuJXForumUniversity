package yunyu.jxforum.core.user.service;

/**
 * 用户归属地（学校 + 校区）。
 * <p>发帖、跑腿下单等模块需要把归属回填到业务行上，但都只关心这两个字段，
 * 单独抽一个只读载体，避免把 {@code UserProfile} 实体到处传。
 *
 * @param schoolId 学校 ID，未设置为 null
 * @param campusId 校区 ID，未设置为 null
 */
public record UserLocation(Long schoolId, Long campusId) {

    public static final UserLocation EMPTY = new UserLocation(null, null);

    public boolean isEmpty() {
        return schoolId == null && campusId == null;
    }
}
