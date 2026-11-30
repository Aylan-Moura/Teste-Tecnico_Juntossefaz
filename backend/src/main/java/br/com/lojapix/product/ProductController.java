package br.com.lojapix.product;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Catálogo")
public class ProductController {
    private final ProductRepository products;

    public ProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/api/products")
    @SecurityRequirement(name = "sessao")
    @ApiResponse(responseCode = "200", description = "Catálogo", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @Operation(summary = "Listar produtos ativos", description = "Os preços são retornados em centavos.")
    public List<ProductResponse> listActive() {
        return products.findAllByActiveTrueOrderByIdAsc().stream()
            .map(product -> new ProductResponse(
                product.getId(), product.getName(), product.getDescription(), product.getPriceCents()))
            .toList();
    }

    public record ProductResponse(Long id, String name, String description, long priceCents) {
    }
}
