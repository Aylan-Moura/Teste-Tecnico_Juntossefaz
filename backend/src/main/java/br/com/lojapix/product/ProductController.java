package br.com.lojapix.product;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {
    private final ProductRepository products;

    public ProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/api/products")
    public List<ProductResponse> listActive() {
        return products.findAllByActiveTrueOrderByIdAsc().stream()
            .map(product -> new ProductResponse(
                product.getId(), product.getName(), product.getDescription(), product.getPriceCents()))
            .toList();
    }

    public record ProductResponse(Long id, String name, String description, long priceCents) {
    }
}
