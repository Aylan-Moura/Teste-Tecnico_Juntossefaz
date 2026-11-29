package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ConfigurationTests {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(LojaPixApplication.class)
        .withPropertyValues("spring.autoconfigure.exclude="
            + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration");

    @Test
    void rejectsMissingGatewayToken() {
        contextRunner.withPropertyValues("gateway.base-url=https://sandbox.invalid/api", "gateway.token=")
            .run(context -> assertThat(context.getStartupFailure()).hasStackTraceContaining("token"));
    }

    @Test
    void rejectsInsecureGatewayUrl() {
        contextRunner.withPropertyValues("gateway.base-url=http://sandbox.invalid/api", "gateway.token=test-token")
            .run(context -> assertThat(context.getStartupFailure()).hasStackTraceContaining("HTTPS"));
    }
}
