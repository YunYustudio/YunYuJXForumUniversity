package yunyu.jxforum.core.support.client;

import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.faceid.v20180301.FaceidClient;
import com.tencentcloudapi.faceid.v20180301.models.IdCardVerificationRequest;
import com.tencentcloudapi.faceid.v20180301.models.IdCardVerificationResponse;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * {@link IdentityVerifyClient} 默认实现。
 * <p>{@code yunyu.identity.mock-enabled=true}（dev 默认）时不调第三方，直接返回核验通过，
 * 仅做身份证号格式校验；prod profile 必须置 false 并配置腾讯云 secretId/secretKey。
 * <p>真实环境（mock 关闭）调用<b>腾讯云慧眼·身份信息认证（二要素核验 IdCardVerification）</b>，
 * 将「姓名 + 身份证号」与公安权威库比对，是商用校园论坛/跑腿员实名身份证认证的主流方案（微信小程序官方推荐底层）。
 * <p>HMAC-SHA256 摘要用于身份证号不可逆存储，防一证多号（合规要求）。
 * <p><b>fail-closed</b>：任何异常或 Result != "0" 一律视为不通过，绝不返回 verified=true，
 * 防止任意假身份证通过实名核验。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IdentityVerifyClientImpl implements IdentityVerifyClient {

    private static final Pattern ID_CARD_PATTERN =
            Pattern.compile("^\\d{17}[\\dXx]$");

    private final IdentityVerifyProperties properties;

    @PostConstruct
    void warnIfMisconfigured() {
        if (properties.isMockEnabled()) {
            log.warn("[IDENTITY] mock 实名核验已开启（yunyu.identity.mock-enabled=true），不会调用腾讯云慧眼，仅限开发/联调环境");
        } else if (!StringUtils.hasText(properties.getSecretId()) || !StringUtils.hasText(properties.getSecretKey())) {
            log.error("[IDENTITY] mock 核验已关闭但未配置 secretId/secretKey，实名核验接口将不可用");
        }
    }

    @Override
    public IdentityVerifyResult verify(String realName, String idCard) {
        if (!StringUtils.hasText(realName)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "真实姓名不能为空");
        }
        if (!StringUtils.hasText(idCard) || !ID_CARD_PATTERN.matcher(idCard).matches()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "身份证号格式不正确");
        }

        if (properties.isMockEnabled()) {
            log.info("[IDENTITY] mock 核验通过 realName={} idCardLast4={}", realName, idCard.substring(idCard.length() - 4));
            return new IdentityVerifyResult(true, realName, idCard.substring(idCard.length() - 4));
        }

        if (!StringUtils.hasText(properties.getSecretId()) || !StringUtils.hasText(properties.getSecretKey())) {
            log.error("[IDENTITY] 缺少 secretId/secretKey，无法调用腾讯云慧眼");
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "实名核验服务未配置，请联系管理员");
        }

        // 真实环境：调腾讯云慧眼身份证二要素核验
        return callTencentCloud(realName, idCard);
    }

    /**
     * 腾讯云慧眼·身份信息认证（二要素核验）：姓名 + 身份证号与公安权威库比对。
     *
     * <p>响应 {@code Result} 为字符串："0"=一致，"1"=不一致，"2"=无记录。
     * fail-closed：非 "0" 或调用异常一律视为不通过，绝不返回 verified=true。
     */
    private IdentityVerifyResult callTencentCloud(String realName, String idCard) {
        try {
            Credential cred = new Credential(properties.getSecretId(), properties.getSecretKey());
            // 两参构造器：endpoint 由 SDK 按 region 解析为 faceid.tencentcloudapi.com（与配置 apiUrl 默认一致）
            FaceidClient client = new FaceidClient(cred, properties.getRegion());

            IdCardVerificationRequest req = new IdCardVerificationRequest();
            req.setName(realName);
            req.setIdCard(idCard);

            IdCardVerificationResponse resp = client.IdCardVerification(req);
            String result = resp.getResult();
            if ("0".equals(result)) {
                // 核验一致：verifiedName 用入参真实姓名（响应 Name 为脱敏值，不可作落库全名）
                String last4 = idCard.substring(idCard.length() - 4);
                log.info("[IDENTITY] 腾讯云慧眼二要素核验通过 realName={} last4={}", realName, last4);
                return new IdentityVerifyResult(true, realName, last4);
            }
            log.warn("[IDENTITY] 腾讯云慧眼二要素核验未通过 realName={} result={} desc={}",
                    realName, result, resp.getDescription());
            throw new BizException(ResultCode.BIZ_REALNAME_VERIFY_FAILED,
                    "实名核验未通过：" + (StringUtils.hasText(resp.getDescription())
                            ? resp.getDescription() : "身份信息与公安权威库不一致"));
        } catch (TencentCloudSDKException e) {
            // 核验服务异常：fail-closed，绝不放行
            log.error("[IDENTITY] 腾讯云慧眼核验调用异常 realName={} code={} msg={}",
                    realName, e.getErrorCode(), e.getMessage());
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "实名核验服务暂时不可用，请稍后重试");
        }
    }

    /**
     * 身份证号 HMAC-SHA256 不可逆摘要（用于 runner_identity.id_card_hmac 唯一约束，防一证多号）。
     *
     * @param idCard 身份证号明文
     * @return 64 位十六进制 HMAC 摘要
     */
    @Override
    public String idCardHmac(String idCard) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getHmacKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(idCard.toUpperCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 计算失败", e);
        }
    }
}
