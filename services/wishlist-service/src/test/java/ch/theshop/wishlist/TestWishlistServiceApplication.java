package ch.theshop.wishlist;

import org.springframework.boot.SpringApplication;

public class TestWishlistServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(WishlistServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
