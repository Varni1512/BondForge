package com.yubi.bondforge.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * Configures OpenAPI 3 documentation, mapping {@link BigDecimal} fields to string schema
 * to match plain decimal string serialization.
 */
@Configuration
public class OpenApiConfig {

    static {
        SpringDocUtils.getConfig().replaceWithClass(BigDecimal.class, String.class);
    }

    @Bean
    public OpenAPI bondForgeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("BondForge Fixed-Income Pricing API")
                        .version("1.0.0")
                        .description("Deterministic high-precision bond pricing, YTM solver, and risk analytics API. "
                                + "High-precision BigDecimal response values are serialized as plain decimal strings."));
    }
}
