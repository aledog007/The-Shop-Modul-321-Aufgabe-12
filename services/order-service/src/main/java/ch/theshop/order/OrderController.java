package ch.theshop.order;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Order endpoints. The gateway sets X-User-Id from the JWT, see docs/contracts.md. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

  private final OrderService orderService;
  private final OrderRepository orderRepository;

  OrderController(OrderService orderService, OrderRepository orderRepository) {
    this.orderService = orderService;
    this.orderRepository = orderRepository;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  Order create(@RequestHeader("X-User-Id") Long userId) {
    return orderService.createOrder(userId);
  }

  @GetMapping
  List<Order> list(@RequestHeader("X-User-Id") Long userId) {
    return orderRepository.findByUserId(userId);
  }

  @GetMapping("/{id}")
  Order get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
    // 404 instead of 403, so nobody can find out which order ids exist
    return orderRepository
        .findByIdAndUserId(id, userId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
  }
}
