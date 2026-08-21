package yunyu.jxforum.core.runner.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.runner.dto.AdminRunnerCertifyRequest;
import yunyu.jxforum.core.runner.dto.RealnameCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerProfileQuery;
import yunyu.jxforum.core.runner.vo.RunnerProfileVO;

/**
 * 跑腿员服务（设计文档 4.3）。
 * <p>包含<b>校园认证</b>（certify_status）和<b>实名认证</b>（realname_status + runner_identity 表）。
 * 接单前置条件：校园认证 + 实名认证均需 approved（设计文档要求双认证）。
 */
public interface RunnerService {

    /** 提交校园认证申请（→ submitted）。 */
    RunnerProfileVO certify(Long userId, RunnerCertifyRequest request);

    /** 提交实名认证（第三方核验 + HMAC 绑定，→ approved/rejected）。 */
    RunnerProfileVO realnameCertify(Long userId, RealnameCertifyRequest request);

    /** 查看自己的档案（无档案返回 none 视图）。 */
    RunnerProfileVO getProfile(Long userId);

    /** 管理后台分页。 */
    PageResult<RunnerProfileVO> adminPage(RunnerProfileQuery query);

    /** 后台审核（approve / reject）。 */
    void adminHandle(Long adminId, Long id, AdminRunnerCertifyRequest request);

    /**
     * 校验跑腿员校园认证 + 实名认证均已通过。
     * <p>先校验校园认证（BIZ_RUNNER_NOT_CERTIFIED），再校验实名认证（BIZ_RUNNER_NOT_REALNAMED）。
     */
    void requireCertified(Long userId);

    /** 返回已认证校区 ID（未认证返回 null）。 */
    Long getCertifiedCampusId(Long userId);

    /** 接单统计 +1。 */
    void incrTotalOrders(Long userId);

    /** 完成统计 +1。 */
    void incrTotalCompleted(Long userId);

    /** 取消统计 +1。 */
    void incrTotalCancelled(Long userId);
}
