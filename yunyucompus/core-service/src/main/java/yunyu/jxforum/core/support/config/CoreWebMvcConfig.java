package yunyu.jxforum.core.support.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.common.storage.FileStorageProperties;
import yunyu.jxforum.common.storage.FileStorageService;
import yunyu.jxforum.common.storage.LocalFileStorageServiceImpl;
import yunyu.jxforum.core.support.auth.AdminAuthInterceptor;
import yunyu.jxforum.core.support.auth.AuthInterceptor;
import yunyu.jxforum.core.support.auth.ForumAdminRoleInterceptor;
import yunyu.jxforum.core.support.auth.AuthProperties;
import yunyu.jxforum.core.support.auth.CurrentUserIdArgumentResolver;
import yunyu.jxforum.core.support.auth.InternalAuthInterceptor;
import yunyu.jxforum.core.support.auth.UploadRateLimitInterceptor;
import yunyu.jxforum.core.support.client.InternalProperties;
import yunyu.jxforum.core.support.idempotent.IdempotentInterceptor;
import yunyu.jxforum.core.support.storage.CosFileStorageServiceImpl;
import yunyu.jxforum.core.support.storage.RoutingFileStorageService;

/**
 * Web 层装配：拦截器链 + 自定义参数解析器 + 静态资源 + 文件存储 Bean。
 * <p>顺序：登录态解析 → 内部令牌校验 → 管理员校验 → 上传频率限制 → 幂等抢占。文档/探活/监控路径全部排除。
 * <p>{@code /api/internal/**} 是服务间通道（digital → core），不带 JWT，因此从登录态解析中排除，
 * 改由 {@link InternalAuthInterceptor} 强校验 {@code X-Internal-Token}。
 */
@Configuration
@RequiredArgsConstructor
public class CoreWebMvcConfig implements WebMvcConfigurer {

    private static final String[] EXCLUDE_PATTERNS = {
            "/api/hello",
            "/error",
            "/actuator/**",
            "/doc.html",
            "/webjars/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",
            "/favicon.ico",
            // 微信支付异步通知：公网回调，不走 JWT，由微信签名验签保证合法性（fail-closed）
            "/api/payment/notify/**"
    };

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthProperties authProperties;
    private final InternalProperties internalProperties;
    private final StringRedisTemplate stringRedisTemplate;
    private final FileStorageProperties fileStorageProperties;
    private final SysConfigReader sysConfigReader;

    /** 本地文件存储实现（COS 未配置时由路由回退使用）。 */
    @Bean
    public LocalFileStorageServiceImpl localStorageService() {
        return new LocalFileStorageServiceImpl(fileStorageProperties);
    }

    /** COS 存储实现（凭据来自系统配置，缺失时由路由回退本地）。 */
    @Bean
    public CosFileStorageServiceImpl cosFileStorageService() {
        return new CosFileStorageServiceImpl(sysConfigReader, fileStorageProperties);
    }

    /** 文件存储 Bean：按配置动态路由本地 / COS（默认本地，配好 COS 即切换）。 */
    @Bean
    public FileStorageService fileStorageService(LocalFileStorageServiceImpl localStorageService,
                                                 CosFileStorageServiceImpl cosFileStorageService) {
        return new RoutingFileStorageService(sysConfigReader, localStorageService, cosFileStorageService);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(jwtTokenProvider, authProperties))
                .addPathPatterns("/api/**")
                .excludePathPatterns(EXCLUDE_PATTERNS)
                .excludePathPatterns("/api/internal/**")
                .order(10);

        registry.addInterceptor(new InternalAuthInterceptor(internalProperties))
                .addPathPatterns("/api/internal/**")
                .order(15);

        registry.addInterceptor(new AdminAuthInterceptor(authProperties, internalProperties))
                .addPathPatterns("/api/admin/**")
                .order(20);

        // 论坛管理员前台通道：只认 role（campus_admin），不查后台网页体系的 perms
        registry.addInterceptor(new ForumAdminRoleInterceptor())
                .addPathPatterns("/api/forum-admin/**")
                .order(18);

        registry.addInterceptor(new UploadRateLimitInterceptor(stringRedisTemplate))
                .addPathPatterns("/api/upload/**", "/api/admin/upload/**")
                .order(25);

        registry.addInterceptor(new IdempotentInterceptor(stringRedisTemplate))
                .addPathPatterns("/api/**")
                .excludePathPatterns(EXCLUDE_PATTERNS)
                .order(30);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserIdArgumentResolver());
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 本地文件存储静态资源映射：/uploads/** → 物理目录
        String basePath = fileStorageProperties.getLocalBasePath();
        if (!basePath.endsWith("/") && !basePath.endsWith("\\")) {
            basePath = basePath + "/";
        }
        registry.addResourceHandler(fileStorageProperties.getLocalBaseUrl() + "/**")
                .addResourceLocations("file:" + basePath);
    }
}
