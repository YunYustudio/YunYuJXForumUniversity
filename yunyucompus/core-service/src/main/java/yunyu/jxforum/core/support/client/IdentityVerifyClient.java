package yunyu.jxforum.core.support.client;

/**
 * 身份证实名核验客户端（腾讯云 / 阿里云 E-ID 等第三方核验服务抽象）。
 * <p>抽象成接口是为了让 Service 层可单测、也便于 dev 环境 mock。
 */
public interface IdentityVerifyClient {

    /**
     * 提交身份证二要素核验（姓名 + 身份证号）。
     *
     * @param realName 真实姓名
     * @param idCard   身份证号（18位）
     * @return 核验结果；失败抛 {@code BizException}
     */
    IdentityVerifyResult verify(String realName, String idCard);

    /**
     * 身份证号 HMAC-SHA256 不可逆摘要（用于 runner_identity.id_card_hmac 唯一约束，防一证多号）。
     *
     * @param idCard 身份证号明文
     * @return 64 位十六进制 HMAC 摘要
     */
    String idCardHmac(String idCard);

    /**
     * 身份证核验结果。
     */
    record IdentityVerifyResult(boolean verified, String verifiedName, String idCardLast4) {
    }
}
