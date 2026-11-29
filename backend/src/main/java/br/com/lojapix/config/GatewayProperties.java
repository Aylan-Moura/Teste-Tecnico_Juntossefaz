package br.com.lojapix.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("gateway")
public record GatewayProperties(@NotNull URI baseUrl, @NotBlank String token, boolean simulationEnabled) {
    private static final URI SANDBOX = URI.create("https://www.juntosefaz.com.br/gateway/api/v1");

    public boolean isSimulationAvailable() {
        return simulationEnabled && SANDBOX.equals(baseUrl);
    }

    @AssertTrue(message = "Gateway base URL must use HTTPS with a host and no user info, query or fragment")
    public boolean isSecureBaseUrl() {
        return baseUrl == null || (
            "https".equalsIgnoreCase(baseUrl.getScheme())
                && baseUrl.getHost() != null
                && baseUrl.getUserInfo() == null
                && baseUrl.getQuery() == null
                && baseUrl.getFragment() == null
        );
    }

    @Override
    public String toString() {
        return "GatewayProperties";
    }
}
