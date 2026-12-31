package ch.theshop.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** All items of an order are reserved or none. With a real database, because of the rollback. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
class ReservationServiceTest {

  @Autowired private ReservationService reservationService;
  @Autowired private ReservationRepository reservationRepository;
  @Autowired private ProductRepository productRepository;

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    reservationRepository.deleteAll();
    productRepository.deleteAll();
  }

  @Test
  void enoughStockIsReducedAndReserved() {
    Long cup = saveProduct(10);
    Long plate = saveProduct(20);

    reservationService.reserve(order(7L, item(cup, 2), item(plate, 1)));

    assertThat(stockOf(cup)).isEqualTo(8);
    assertThat(stockOf(plate)).isEqualTo(19);
    assertThat(reservationRepository.findByOrderId(7L))
        .extracting(Reservation::getProductId, Reservation::getQuantity)
        .containsExactlyInAnyOrder(tuple(cup, 2), tuple(plate, 1));
  }

  @Test
  void exactlyTheAvailableStockCanBeReserved() {
    Long cup = saveProduct(3);

    reservationService.reserve(order(7L, item(cup, 3)));

    assertThat(stockOf(cup)).isZero();
  }

  @Test
  void oneMissingItemMeansNothingIsReserved() {
    Long cup = saveProduct(10);
    Long bottle = saveProduct(1);

    assertThatThrownBy(
            () -> reservationService.reserve(order(7L, item(cup, 2), item(bottle, 2))))
        .isInstanceOf(NotEnoughStockException.class)
        .hasMessage("not enough stock for product " + bottle);

    assertThat(stockOf(cup)).isEqualTo(10);
    assertThat(stockOf(bottle)).isEqualTo(1);
    assertThat(reservationRepository.count()).isZero();
  }

  @Test
  void unknownProductCannotBeReserved() {
    assertThatThrownBy(() -> reservationService.reserve(order(7L, item(999_999L, 1))))
        .isInstanceOf(NotEnoughStockException.class);
  }

  @Test
  void sameOrderTwiceReducesTheStockOnlyOnce() {
    Long cup = saveProduct(10);

    reservationService.reserve(order(7L, item(cup, 2)));
    reservationService.reserve(order(7L, item(cup, 2)));

    assertThat(stockOf(cup)).isEqualTo(8);
  }

  @Test
  void onlyOneOfTwoOrdersAtTheSameTimeGetsTheLastItem() throws Exception {
    Long cup = saveProduct(1);
    AtomicInteger rejected = new AtomicInteger();

    Thread anna = reserveInBackground(order(7L, item(cup, 1)), rejected);
    Thread ben = reserveInBackground(order(8L, item(cup, 1)), rejected);
    anna.join();
    ben.join();

    assertThat(rejected).hasValue(1);
    assertThat(stockOf(cup)).isZero();
    assertThat(reservationRepository.count()).isEqualTo(1);
  }

  private Thread reserveInBackground(OrderCreated order, AtomicInteger rejected) {
    return Thread.startVirtualThread(
        () -> {
          try {
            reservationService.reserve(order);
          } catch (NotEnoughStockException e) {
            rejected.incrementAndGet();
          }
        });
  }

  private static OrderCreated order(Long orderId, OrderCreated.Item... items) {
    return new OrderCreated(orderId, 42L, List.of(items));
  }

  private static OrderCreated.Item item(Long productId, int quantity) {
    return new OrderCreated.Item(productId, quantity);
  }

  private Long saveProduct(int stock) {
    Product product = new Product("Tasse", "Weisse Kaffeetasse", new BigDecimal("19.90"), stock);
    return productRepository.save(product).getId();
  }

  private int stockOf(Long productId) {
    return productRepository.findById(productId).orElseThrow().getStock();
  }
}
