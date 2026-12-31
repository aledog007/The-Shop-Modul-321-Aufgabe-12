package ch.theshop.wishlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Wishlist endpoints with a real database, see docs/contracts.md. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
class WishlistControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private WishlistItemRepository wishlistItemRepository;

  // tests must not influence each other
  @BeforeEach
  void cleanUp() {
    wishlistItemRepository.deleteAll();
  }

  @Test
  void newUserHasAnEmptyWishlist() throws Exception {
    getWishlistOfUser42().andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void addedProductIsShownWithProductIdAndTimeOnly() throws Exception {
    addToWishlist("{\"productId\": 1}").andExpect(status().isCreated());

    getWishlistOfUser42()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].productId").value(1))
        .andExpect(jsonPath("$[0].addedAt").isString())
        .andExpect(jsonPath("$[0].*", hasSize(2)));
  }

  @Test
  void sameProductAgainIsConflictAndStaysOnce() throws Exception {
    addToWishlist("{\"productId\": 1}").andExpect(status().isCreated());

    addToWishlist("{\"productId\": 1}")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Product is already on the wishlist"));

    assertThat(wishlistItemRepository.count()).isEqualTo(1);
  }

  @Test
  void missingProductIdIsBadRequest() throws Exception {
    addToWishlist("{}").andExpect(status().isBadRequest());
  }

  @Test
  void removingDeletesOnlyThisProduct() throws Exception {
    wishlistItemRepository.save(new WishlistItem(42L, 1L));
    wishlistItemRepository.save(new WishlistItem(42L, 2L));

    removeFromWishlist(1).andExpect(status().isNoContent());

    assertThat(wishlistItemRepository.findByUserId(42L))
        .extracting(WishlistItem::getProductId)
        .containsExactly(2L);
  }

  @Test
  void removingProductThatIsNotOnTheWishlistIsNotFound() throws Exception {
    removeFromWishlist(1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product is not on the wishlist"));
  }

  @Test
  void showsOnlyTheOwnWishlist() throws Exception {
    wishlistItemRepository.save(new WishlistItem(42L, 1L));
    wishlistItemRepository.save(new WishlistItem(42L, 2L));
    wishlistItemRepository.save(new WishlistItem(99L, 3L));

    getWishlistOfUser42()
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].productId", containsInAnyOrder(1, 2)));
  }

  @Test
  void productOnTheWishlistOfSomeoneElseCannotBeRemoved() throws Exception {
    wishlistItemRepository.save(new WishlistItem(99L, 1L));

    removeFromWishlist(1)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.detail").value("Product is not on the wishlist"));

    assertThat(wishlistItemRepository.findByUserId(99L)).hasSize(1);
  }

  @Test
  void twoUsersCanSaveTheSameProduct() throws Exception {
    wishlistItemRepository.save(new WishlistItem(99L, 1L));

    addToWishlist("{\"productId\": 1}").andExpect(status().isCreated());

    assertThat(wishlistItemRepository.count()).isEqualTo(2);
  }

  private ResultActions getWishlistOfUser42() throws Exception {
    return mockMvc.perform(get("/api/wishlist").header("X-User-Id", 42));
  }

  private ResultActions addToWishlist(String body) throws Exception {
    return mockMvc.perform(
        post("/api/wishlist/items")
            .header("X-User-Id", 42)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private ResultActions removeFromWishlist(long productId) throws Exception {
    return mockMvc.perform(delete("/api/wishlist/items/" + productId).header("X-User-Id", 42));
  }
}
