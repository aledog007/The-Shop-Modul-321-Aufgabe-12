package ch.theshop.inventory;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Product endpoints, see docs/contracts.md. */
@RestController
@RequestMapping("/api/products")
public class ProductController {

  private final ProductService productService;

  ProductController(ProductService productService) {
    this.productService = productService;
  }

  @GetMapping
  List<Product> list() {
    return productService.findAll();
  }

  @GetMapping("/{id}")
  Product get(@PathVariable Long id) {
    return productService.findById(id);
  }

  @PutMapping("/{id}/stock")
  Product restock(@PathVariable Long id, @RequestBody RestockRequest request) {
    return productService.restock(id, request.quantity());
  }
}
