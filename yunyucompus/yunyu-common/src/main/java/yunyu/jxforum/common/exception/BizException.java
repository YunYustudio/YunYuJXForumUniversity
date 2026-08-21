package yunyu.jxforum.common.exception;

import java.io.Serial;

import yunyu.jxforum.common.enums.ResultCode;

/**
 * 业务异常：由 Service 层主动抛出，统一由 {@link GlobalExceptionHandler} 转成 {@code R.fail}。
 * 不携带堆栈（性能优先），基础设施细节不外泄。
 */
public class BizException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String code;

    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage(), null, false, false);
        this.code = resultCode.getCode();
    }

    public BizException(ResultCode resultCode, String message) {
        super(message, null, false, false);
        this.code = resultCode.getCode();
    }

    public BizException(String code, String message) {
        super(message, null, false, false);
        this.code = code;
    }

    public static BizException of(ResultCode resultCode) {
        return new BizException(resultCode);
    }

    /** 沿用错误码，但给出更贴合场景的提示语。 */
    public static BizException of(ResultCode resultCode, String message) {
        return new BizException(resultCode, message);
    }

    public String getCode() {
        return code;
    }
}
