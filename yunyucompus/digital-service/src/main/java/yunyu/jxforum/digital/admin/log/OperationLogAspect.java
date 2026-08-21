package yunyu.jxforum.digital.admin.log;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.digital.admin.entity.SystemOperationLog;
import yunyu.jxforum.digital.admin.service.OperationLogService;
import yunyu.jxforum.digital.support.auth.AdminContext;

/**
 * 管理后台写操作审计切面。
 * <p>采集范围：路径以 {@code /api/admin} 开头且方法非 GET 的控制器方法（登录接口单独放行采集）。
 * 请求参数写库前脱敏（password/token/secret 等一律替换为 ***），超长截断，保证 json 列可控。
 * 切面自身任何异常都不得影响主流程。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final int MAX_PARAM_LENGTH = 3000;

    /** 需要脱敏的字段名（小写包含匹配）。 */
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "oldpassword", "newpassword", "passwordhash",
            "token", "secret", "accesstoken", "credential", "sessionkey",
            "appsecret", "payprivatekey", "paypublickey", "cossecretkey",
            "cossecretid", "apisecret", "apikey", "privatekey",
            "jwtsecret", "internaltoken", "merchantkey", "apiv3key");

    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    @Pointcut("within(yunyu.jxforum.digital..controller..*) "
            + "&& @within(org.springframework.web.bind.annotation.RestController)")
    public void adminController() {
    }

    @Around("adminController()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = currentRequest();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        OperationLog marker = signature.getMethod().getAnnotation(OperationLog.class);
        if (!shouldRecord(request, marker)) {
            return joinPoint.proceed();
        }

        long start = System.currentTimeMillis();
        int responseCode = 0;
        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            responseCode = 1;
            throw ex;
        } finally {
            try {
                write(request, joinPoint, marker, responseCode, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("采集操作日志异常: {}", e.getMessage());
            }
        }
    }

    private boolean shouldRecord(HttpServletRequest request, OperationLog marker) {
        if (request == null) {
            return false;
        }
        if (marker != null && !marker.enabled()) {
            return false;
        }
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/admin")) {
            return false;
        }
        return !"GET".equalsIgnoreCase(request.getMethod());
    }

    private void write(HttpServletRequest request, ProceedingJoinPoint joinPoint,
                       OperationLog marker, int responseCode, long duration) {
        String path = request.getRequestURI();
        SystemOperationLog entity = new SystemOperationLog();
        entity.setModule(marker != null && StringUtils.hasText(marker.module())
                ? marker.module() : guessModule(path));
        entity.setAction(marker != null && StringUtils.hasText(marker.action())
                ? marker.action() : guessAction(request.getMethod(), path));
        entity.setDescription(marker != null && StringUtils.hasText(marker.value())
                ? marker.value() : joinPoint.getSignature().getName());
        entity.setTargetId(guessTargetId(path));
        entity.setRequestMethod(request.getMethod());
        entity.setRequestPath(truncate(path, 512));
        entity.setRequestParams(serializeArgs(joinPoint.getArgs()));
        entity.setResponseCode(responseCode);
        entity.setOperatorId(AdminContext.get());
        entity.setOperatorName(AdminContext.getUsername());
        entity.setClientIp(clientIp(request));
        entity.setDuration(duration);
        entity.setCreatedAt(Instant.now().toEpochMilli());
        operationLogService.record(entity);
    }

    /** {@code /api/admin/coupon-template/12} → {@code coupon-template}。 */
    private String guessModule(String path) {
        String[] parts = path.split("/");
        return parts.length >= 4 && StringUtils.hasText(parts[3]) ? truncate(parts[3], 64) : "other";
    }

    private String guessAction(String method, String path) {
        if (path.endsWith("/login")) {
            return "login";
        }
        return switch (method.toUpperCase(Locale.ROOT)) {
            case "POST" -> "create";
            case "PUT", "PATCH" -> "update";
            case "DELETE" -> "delete";
            default -> "other";
        };
    }

    /** 路径末段是纯数字时视为业务目标 ID。 */
    private String guessTargetId(String path) {
        String[] parts = path.split("/");
        for (int i = parts.length - 1; i >= 0; i--) {
            if (parts[i].matches("\\d+")) {
                return parts[i];
            }
        }
        return null;
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        List<Object> printable = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof MultipartFile
                    || arg instanceof MultipartFile[]) {
                continue;
            }
            printable.add(arg);
        }
        if (printable.isEmpty()) {
            return "[]";
        }
        try {
            JsonNode node = objectMapper.valueToTree(printable);
            mask(node);
            return truncate(objectMapper.writeValueAsString(node), MAX_PARAM_LENGTH);
        } catch (Exception e) {
            return "[]";
        }
    }

    /** 递归把敏感字段替换为 ***，避免密码明文进审计表。 */
    private void mask(JsonNode node) {
        if (node instanceof ObjectNode obj) {
            Iterator<String> names = obj.fieldNames();
            List<String> hits = new ArrayList<>();
            while (names.hasNext()) {
                String name = names.next();
                if (SENSITIVE_KEYS.contains(name.toLowerCase(Locale.ROOT))) {
                    hits.add(name);
                } else {
                    mask(obj.get(name));
                }
            }
            hits.forEach(name -> obj.put(name, "***"));
        } else if (node instanceof ArrayNode array) {
            array.forEach(this::mask);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            return truncate((comma > 0 ? forwarded.substring(0, comma) : forwarded).trim(), 64);
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return truncate(realIp.trim(), 64);
        }
        return truncate(request.getRemoteAddr(), 64);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }
}
