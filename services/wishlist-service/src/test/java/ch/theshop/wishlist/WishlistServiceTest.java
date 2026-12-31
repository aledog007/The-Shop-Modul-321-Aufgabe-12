package ch.theshop.wishlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class WishlistServiceTest {

  private static final Long USER_ID = 42L;

  private final WishlistItemRepository wishlistItemRepository = mock(WishlistItemRepository.class);
  private final WishlistService wishlistService = new WishlistService(wishlistItemRepository);

  @Test
  void addingSavesTheProductWithTheCurrentTime() {
    when(wishlistItemRepository.findByUserIdAndProductId(USER_ID, 1L)).thenReturn(Optional.empty());

    wishlistService.addItem(USER_ID, 1L);

    ArgumentCaptor<WishlistItem> saved = ArgumentCaptor.forClass(WishlistItem.class);
    verify(wishlistItemRepository).save(saved.capture());
    WishlistItem item = saved.getValue();
    assertThat(item.getUserId()).isEqualTo(USER_ID);
    assertThat(item.getProductId()).isEqualTo(1L);
    assertThat(item.getAddedAt()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
  }

  @Test
  void addingTheSameProductAgainFails() {
    when(wishlistItemRepository.findByUserIdAndProductId(USER_ID, 1L))
        .thenReturn(Optional.of(new WishlistItem(USER_ID, 1L)));

    assertThatThrownBy(() -> wishlistService.addItem(USER_ID, 1L))
        .isInstanceOf(AlreadyOnWishlistException.class);
    verify(wishlistItemRepository, never()).save(any());
  }

  @Test
  void removingDeletesTheItem() {
    WishlistItem item = new WishlistItem(USER_ID, 1L);
    when(wishlistItemRepository.findByUserIdAndProductId(USER_ID, 1L))
        .thenReturn(Optional.of(item));

    wishlistService.removeItem(USER_ID, 1L);

    verify(wishlistItemRepository).delete(item);
  }

  @Test
  void removingProductThatIsNotOnTheWishlistFails() {
    when(wishlistItemRepository.findByUserIdAndProductId(USER_ID, 1L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> wishlistService.removeItem(USER_ID, 1L))
        .isInstanceOf(NotOnWishlistException.class);
    verify(wishlistItemRepository, never()).delete(any());
  }
}
