package ch.theshop.inventory;

import java.util.List;
import org.springframework.stereotype.Service;

/** Reads products and increases their stock. */
@Service
public class ProductService {

  private final ProductRepository productRepository;

  ProductService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  public List<Product> findAll() {
    return productRepository.findAll();
  }

  public Product findById(Long id) {
    return productRepository.findById(id).orElseThrow(ProductNotFoundException::new);
  }

  /** Adds the quantity to the current stock. */
  public Product restock(Long id, int quantity) {
    if (quantity <= 0) {
      throw new InvalidQuantityException();
    }

    Product product = findById(id);
    product.addStock(quantity);
    return productRepository.save(product);
  }
}
