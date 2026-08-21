package yunyu.jxforum.core.support.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 文件上传频率限制（按用户 ID，滑动窗口）。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface UploadRateLimit {
    /** 窗口内最大上传次数。 */
    int max() default 20;
    /** 窗口大小（秒）。 */
    int windowSeconds() default 60;
}
