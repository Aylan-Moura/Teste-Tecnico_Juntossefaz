package br.com.lojapix.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    OpenAPI lojaApi() {
        var components = new Components().addSchemas("ApiProblem", new ObjectSchema()
            .addProperty("type", new StringSchema().format("uri-reference"))
            .addProperty("title", new StringSchema())
            .addProperty("status", new IntegerSchema())
            .addProperty("detail", new StringSchema())
            .addProperty("instance", new StringSchema().format("uri-reference"))
            .addProperty("requestId", new StringSchema().format("uuid")));
        components.addSecuritySchemes("sessao", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
            .in(SecurityScheme.In.COOKIE).name("JSESSIONID")
            .description("Cookie HttpOnly da sessão, recebido pelo navegador após o login."));
        components.addResponses("BadRequest", problem(400, "Bad Request", "Dados da requisição inválidos."));
        components.addResponses("Unauthorized", problem(401, "Unauthorized", "Sessão ou credenciais inválidas."));
        components.addResponses("Forbidden", problem(403, "Forbidden", "Solicitação não autorizada."));
        components.addResponses("NotFound", problem(404, "Not Found", "Recurso indisponível ou não encontrado."));
        components.addResponses("Conflict", problem(409, "Conflict", "A operação conflita com o estado atual."));
        components.addResponses("TooManyRequests", problem(429, "Too Many Requests", "Limite de requisições atingido.")
            .addHeaderObject("Retry-After", new Header().description("Segundos até uma nova tentativa")
                .schema(new IntegerSchema())));
        components.addResponses("BadGateway", problem(502, "Bad Gateway", "Falha ao processar o pagamento no gateway."));
        components.addResponses("Unavailable", problem(503, "Service Unavailable", "Gateway temporariamente indisponível."));
        components.addResponses("Timeout", problem(504, "Gateway Timeout", "O gateway excedeu o tempo de resposta."));

        // O filtro de logout do Spring Security atende a rota sem passar por um controller.
        var logout = new Operation().operationId("logout").addTagsItem("Conta")
            .summary("Encerrar sessão")
            .description("Invalida a sessão do navegador. Exige o cabeçalho X-XSRF-TOKEN.")
            .responses(new ApiResponses()
                .addApiResponse("204", new ApiResponse().description("Sessão encerrada"))
                .addApiResponse("403", new ApiResponse().$ref("#/components/responses/Forbidden")));
        return new OpenAPI()
            .info(new Info().title("Loja Pix API").version("v1")
                .description("""
                    API do catálogo e checkout Pix no sandbox. Use dados fictícios.

                    Para testar a conta no Swagger UI, execute GET /api/auth/session antes de cadastrar ou entrar.
                    O navegador guarda os cookies da mesma origem e o Swagger UI envia X-XSRF-TOKEN a partir de
                    XSRF-TOKEN. O login renova esse token. Consulte a sessão novamente após sair, antes de outra escrita
                    de conta. Use um UUID v4 novo para cada nova tentativa de checkout.
                    """))
            .servers(List.of(new Server().url("/").description("Mesma origem da documentação")))
            .components(components)
            .path("/api/auth/logout", new PathItem().post(logout));
    }

    private static ApiResponse problem(int status, String title, String detail) {
        var content = new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiProblem"))
            .example(Map.of("type", "about:blank", "title", title, "status", status, "detail", detail,
                "requestId", "b5aa663b-8c3d-480e-bb87-44e92222b247"));
        return new ApiResponse().description(detail)
            .addHeaderObject("X-Request-Id", new Header().description("Identificador da requisição")
                .schema(new StringSchema().format("uuid")))
            .content(new Content().addMediaType("application/problem+json", content));
    }
}
