package yunyu.jxforum.digital.support.config;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.digital.support.auth.AdminAuthInterceptor;
import yunyu.jxforum.digital.support.auth.AuthInterceptor;
import yunyu.jxforum.digital.support.auth.AuthProperties;
import yunyu.jxforum.digital.support.auth.CurrentAdminIdArgumentResolver;
import yunyu.jxforum.digital.support.auth.CurrentAdminRoleArgumentResolver;
import yunyu.jxforum.digital.support.auth.CurrentUserIdArgumentResolver;
import yunyu.jxforum.digital.support.client.InternalProperties;

/**
 * digital-service Web 层装配：登录态解析 → 管理员/内部令牌校验 → 自定义参数解析。
 * <p>与 core 同策略：网关不解析 JWT，业务服务自行验签；{@code /api/admin/**} 与 {@code /api/internal/**} 由 AdminAuthInterceptor 守卫。
 */
@Configuration
@RequiredArgsConstructor
public class DigitalWebMvcConfig implements WebMvcConfigurer {

    private static final String[] EXCLUDE_PATTERNS = {
            "/api/hello",
            "/api/admin/hello",
            "/api/admin/login",
            "/error",
            "/actuator/**",
            "/doc.html",
            "/webjars/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/favicon.ico"
    };

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthProperties authProperties;
    private final InternalProperties internalProperties;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(jwtTokenProvider))
                .addPathPatterns("/api/**")
                .excludePathPatterns(EXCLUDE_PATTERNS)
                .order(10);

        registry.addInterceptor(new AdminAuthInterceptor(authProperties, internalProperties, jwtTokenProvider))
                .addPathPatterns("/api/admin/**", "/api/internal/**")
                .excludePathPatterns(EXCLUDE_PATTERNS)
                .order(20);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserIdArgumentResolver());
        resolvers.add(new CurrentAdminIdArgumentResolver());
        resolvers.add(new CurrentAdminRoleArgumentResolver());
    }
}
