package br.com.lojapix.order;

import br.com.lojapix.auth.AccountIdentity;
import br.com.lojapix.gateway.PaymentGateway;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Tag(name = "Pedidos")
@RequestMapping("/api/orders")
public class OrderController {
    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    @Operation(summary = "Criar pedido Pix",
        description = "O preço vem do catálogo. A mesma chave e os mesmos dados recuperam o pedido existente. Com sessão, envie X-XSRF-TOKEN.")
    @ApiResponse(responseCode = "200", description = "Repetição de uma criação já concluída", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
    @ApiResponse(responseCode = "502", ref = "#/components/responses/BadGateway")
    @ApiResponse(responseCode = "503", ref = "#/components/responses/Unavailable")
    @ApiResponse(responseCode = "504", ref = "#/components/responses/Timeout")
    @ApiResponse(responseCode = "201", description = "Pedido criado", useReturnTypeSchema = true,
        headers = @Header(name = "Location", description = "Caminho do novo pedido"))
    public ResponseEntity<OrderResponse> create(
        @Parameter(description = "UUID v4 novo para cada compra. Mantenha a chave privada.",
            schema = @Schema(type = "string", format = "uuid"), example = "6afb7051-3db4-4811-a593-22fe867ab429")
        @RequestHeader(IDEMPOTENCY_KEY) String key,
        @Parameter(description = "Use true para exigir uma sessão autenticada na criação.")
        @RequestHeader(name = "X-Account-Checkout", defaultValue = "false") boolean accountCheckout,
        @Valid @RequestBody CreateOrderRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal AccountIdentity account
    ) {
        if (accountCheckout && account == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Entre novamente para criar um pedido na conta.");
        }
        var result = orders.create(key, request, ownerId(account));
        var response = result.created()
            ? ResponseEntity.created(URI.create("/api/orders/" + result.order().id()))
            : ResponseEntity.ok();
        return response.cacheControl(CacheControl.noStore()).body(result.order());
    }

    @GetMapping
    @SecurityRequirement(name = "sessao")
    @Operation(summary = "Listar pedidos da conta",
        description = "Exige sessão. Retorna até 20 pedidos por página, do mais recente ao mais antigo.")
    @ApiResponse(responseCode = "200", description = "Histórico paginado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    public ResponseEntity<OrderHistory> history(
        @Parameter(hidden = true) @AuthenticationPrincipal AccountIdentity account,
        @Parameter(description = "Índice da página, começando em zero.", schema = @Schema(minimum = "0"))
        @RequestParam(defaultValue = "0") int page
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orders.history(account.id(), page));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar pedido",
        description = "Retorna o estado do banco local. Use a sessão do dono para pedidos da conta ou a chave original para pedidos anônimos.")
    @ApiResponse(responseCode = "200", description = "Pedido encontrado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    public ResponseEntity<OrderResponse> get(
        @PathVariable UUID id,
        @Parameter(description = "Chave UUID v4 original, exigida para pedido anônimo.")
        @RequestHeader(name = IDEMPOTENCY_KEY, required = false) String key,
        @Parameter(hidden = true) @AuthenticationPrincipal AccountIdentity account
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orders.get(id, key, ownerId(account)));
    }

    @PostMapping("/{id}/simulate")
    @Operation(summary = "Simular desfecho do Pix",
        description = "Disponível no sandbox quando habilitado. Use a chave original. Para pedidos da conta, use também a sessão do dono e X-XSRF-TOKEN.")
    @ApiResponse(responseCode = "200", description = "Pedido atualizado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @ApiResponse(responseCode = "429", ref = "#/components/responses/TooManyRequests")
    @ApiResponse(responseCode = "502", ref = "#/components/responses/BadGateway")
    @ApiResponse(responseCode = "503", ref = "#/components/responses/Unavailable")
    @ApiResponse(responseCode = "504", ref = "#/components/responses/Timeout")
    public ResponseEntity<OrderResponse> simulate(
        @PathVariable UUID id,
        @Parameter(required = true, description = "Chave UUID v4 original da criação.")
        @RequestHeader(name = IDEMPOTENCY_KEY, required = false) String key,
        @Valid @RequestBody SimulationRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal AccountIdentity account
    ) {
        var action = PaymentGateway.Action.valueOf(request.action().toUpperCase(Locale.ROOT));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orders.simulate(id, key, action, ownerId(account)));
    }

    private static UUID ownerId(AccountIdentity account) {
        return account == null ? null : account.id();
    }

    public record SimulationRequest(
        @Schema(allowableValues = {"approve", "decline", "cancel", "expire"}, example = "approve")
        @NotBlank @Pattern(regexp = "approve|decline|cancel|expire") String action
    ) {
    }
}
