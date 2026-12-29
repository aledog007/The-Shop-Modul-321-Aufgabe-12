package ch.theshop.account;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for accounts. */
public interface AccountRepository extends JpaRepository<Account, Long> {

  boolean existsByEmail(String email);

  Optional<Account> findByEmail(String email);
}
