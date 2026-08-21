package yunyu.jxforum.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import yunyu.jxforum.common.constant.CommonConstants;

/**
 * Knife4j / OpenAPI3 基础信息，两个业务服务共用。
 */
@Configuration
public class OpenApiConfig {

    @Value("${spring.application.name:yunyu-service}")
    private String applicationName;

    @Value("${yunyu.api-doc.version:1.0.0}")
    private String apiVersion;

    @Bean
    public OpenAPI yunyuOpenAPI() {
        SecurityScheme bearer = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .in(SecurityScheme.In.HEADER)
                .name(CommonConstants.HEADER_AUTHORIZATION);

        return new OpenAPI()
                .info(new Info()
                        .title("JX蕴宇高校论坛 · " + applicationName)
                        .description("统一响应格式 {code, message, data}；分页 {list, total, hasMore}；写接口支持 Idempotency-Key")
                        .version(apiVersion)
                        .contact(new Contact().name("蕴宇（JX蕴宇）"))
                        .license(new License().name("Commercial - All Rights Reserved")))
                .components(new Components().addSecuritySchemes("bearerAuth", bearer))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
