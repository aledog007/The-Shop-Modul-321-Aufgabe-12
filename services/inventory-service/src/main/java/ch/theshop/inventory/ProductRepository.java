package ch.theshop.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Database access for products. */
public interface ProductRepository extends JpaRepository<Product, Long> {

  /**
   * Checks and reduces the stock in one step, so two orders cannot both get the last item.
   *
   * @return 1 if the stock was reduced, 0 if there is not enough or the product does not exist
   */
  @Modifying
  @Query("update Product p set p.stock = p.stock - :quantity "
      + "where p.id = :id and p.stock >= :quantity")
  int reduceStock(Long id, int quantity);
}
