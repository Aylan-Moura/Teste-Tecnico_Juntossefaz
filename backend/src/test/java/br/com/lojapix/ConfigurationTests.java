package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lojapix.config.GatewayProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.TestConfiguration;

class ConfigurationTests {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(GatewayConfiguration.class);

    @TestConfiguration(proxyBeanMethods = false)
    @EnableConfigurationProperties(GatewayProperties.class)
    static class GatewayConfiguration {
    }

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

    @Test
    void simulationRequiresExplicitEnablementAndTheKnownSandbox() {
        var configured = contextRunner.withPropertyValues("gateway.token=test-token");
        var sandbox = configured.withPropertyValues(
            "gateway.base-url=https://www.juntosefaz.com.br/gateway/api/v1");
        sandbox.run(context -> assertThat(context.getBean(GatewayProperties.class).isSimulationAvailable()).isFalse());
        sandbox.withPropertyValues("gateway.simulation-enabled=true")
            .run(context -> assertThat(context.getBean(GatewayProperties.class).isSimulationAvailable()).isTrue());
        configured.withPropertyValues("gateway.base-url=https://sandbox.invalid/api", "gateway.simulation-enabled=true")
            .run(context -> assertThat(context.getBean(GatewayProperties.class).isSimulationAvailable()).isFalse());
    }
}
