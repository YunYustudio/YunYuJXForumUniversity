package yunyu.jxforum.core.support.idempotent;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 写接口幂等（设计文档第七章：所有写接口支持 {@code Idempotency-Key}）。
 * <p>语义是「支持」而非「强制」：客户端不传 header 时正常放行，传了则同 key 在 TTL 内只允许成功进入一次。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {

    /** 业务域，用于拼 Redis Key：{@code idem:{biz}:{key}}。 */
    String biz();

    /** 幂等窗口（秒）。 */
    long ttlSeconds() default CoreConstants.TTL_IDEMPOTENT_SECONDS;
}
