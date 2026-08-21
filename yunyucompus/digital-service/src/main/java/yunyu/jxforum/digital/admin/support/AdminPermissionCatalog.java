package yunyu.jxforum.digital.admin.support;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.admin.vo.AdminPermissionOptionVO;

/** 后台 RBAC 权限的唯一目录，KEY 用于鉴权，中文属性仅用于运营界面。 */
public final class AdminPermissionCatalog {

    private static final List<AdminPermissionOptionVO> OPTIONS = List.of(
            option("*", "全部权限", "特殊权限", "仅超级管理员拥有，自动包含当前及未来新增权限", "wildcard", false),
            option("dashboard", "访问工作台", "工作台", "查看后台工作台与概览数据", "menu", true),
            option("post:list", "查看帖子", "内容管理", "查看帖子列表与详情", "api", true),
            option("post:audit", "审核与处置帖子", "内容管理", "审核、下架或删除帖子", "api", true),
            option("comment:list", "查看评论", "内容管理", "查看评论列表与详情", "api", true),
            option("comment:audit", "审核与处置评论", "内容管理", "审核或删除评论", "api", true),
            option("report:list", "查看举报", "内容管理", "查看用户举报记录", "api", true),
            option("report:handle", "处理举报", "内容管理", "受理、驳回或完成举报", "api", true),
            option("user:list", "查看论坛用户", "用户管理", "查看论坛用户列表与详情", "api", true),
            option("user:create", "新增论坛用户", "用户管理", "后台手动建档新增论坛用户", "api", true),
            option("user:edit", "编辑论坛用户", "用户管理", "编辑论坛用户资料（昵称/手机号/学号/校区等）", "api", true),
            option("user:delete", "删除论坛用户", "用户管理", "软删除论坛用户（用户与资料表）", "api", true),
            option("user:ban", "管理用户状态", "用户管理", "封禁或解禁论坛用户", "api", true),
            option("user:role", "调整用户角色", "用户管理", "调整普通用户与论坛管理员身份", "api", true),
            option("errand:list", "查看跑腿业务", "跑腿管理", "查看跑腿订单与跑腿员申请", "api", true),
            option("errand:handle", "处理跑腿业务", "跑腿管理", "处理订单与审核跑腿员", "api", true),
            option("coupon:list", "查看优惠券", "运营管理", "查看优惠券及领取记录", "api", true),
            option("coupon:edit", "管理优惠券", "运营管理", "新增、修改和停用优惠券", "api", true),
            option("activity:list", "查看活动", "运营管理", "查看校园活动", "api", true),
            option("activity:edit", "管理活动", "运营管理", "新增、修改和下架活动", "api", true),
            option("guide:list", "查看校园指南", "运营管理", "查看校园指南", "api", true),
            option("guide:edit", "管理校园指南", "运营管理", "新增、修改和下架校园指南", "api", true),
            option("broadcast:list", "查看广播通知", "消息管理", "查看广播通知记录", "api", true),
            option("broadcast:edit", "管理广播通知", "消息管理", "创建、修改和撤回广播通知", "api", true),
            option("push:list", "查看消息推送", "消息管理", "查看推送任务与发送记录", "api", true),
            option("push:send", "发送消息推送", "消息管理", "创建并发送消息推送", "api", true),
            option("points:list", "查看积分记录", "数据管理", "查看积分流水与统计", "menu", true),
            option("config:view", "查看系统配置", "系统管理", "查看系统、学校及内容安全配置", "api", true),
            option("config:edit", "修改系统配置", "系统管理", "修改系统、学校及内容安全配置", "api", true),
            option("log:list", "查看操作日志", "系统管理", "查看后台操作日志", "api", true),
            option("admin:list", "查看管理员", "权限管理", "查看后台管理员列表与详情", "api", true),
            option("admin:edit", "管理管理员", "权限管理", "新增、修改和删除后台管理员", "api", true),
            option("role:list", "查看角色", "权限管理", "查看角色及其权限", "api", true),
            option("role:edit", "管理角色", "权限管理", "新增、修改和删除角色", "api", true));

    private static final Map<String, AdminPermissionOptionVO> BY_KEY = buildIndex();

    private AdminPermissionCatalog() {
    }

    public static List<AdminPermissionOptionVO> options() {
        return OPTIONS;
    }

    public static void validate(List<String> permissions, boolean wildcardAllowed) {
        if (permissions == null) {
            return;
        }
        List<String> invalid = permissions.stream()
                .map(value -> value == null ? "" : value.trim())
                .filter(value -> !BY_KEY.containsKey(value)
                        || (!wildcardAllowed && !BY_KEY.get(value).assignable()))
                .distinct()
                .toList();
        if (!invalid.isEmpty()) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID,
                    "存在无效或不可分配的权限标识：" + String.join("、", invalid));
        }
    }

    private static AdminPermissionOptionVO option(String key, String name, String groupName,
                                                    String description, String scope, boolean assignable) {
        return new AdminPermissionOptionVO(key, name, groupName, description, scope, assignable);
    }

    private static Map<String, AdminPermissionOptionVO> buildIndex() {
        Map<String, AdminPermissionOptionVO> result = new LinkedHashMap<>();
        OPTIONS.forEach(option -> result.put(option.key(), option));
        return Map.copyOf(result);
    }
}
