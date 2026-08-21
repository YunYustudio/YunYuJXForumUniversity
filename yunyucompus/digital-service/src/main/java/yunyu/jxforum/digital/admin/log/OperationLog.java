package yunyu.jxforum.digital.admin.log;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注管理后台写操作，供 {@link OperationLogAspect} 采集更精确的模块/动作/描述。
 * <p>不标注也会被自动采集（模块由路径推断），标注只是为了让审计列表更可读。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /** 模块，如 coupon / activity / admin。 */
    String module() default "";

    /** 动作：create / update / delete / login / other。 */
    String action() default "";

    /** 操作描述。 */
    String value() default "";

    /** 是否记录，设为 false 可跳过（如高频无意义接口）。 */
    boolean enabled() default true;
}
