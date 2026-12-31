package ch.theshop.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of register and login. The rules are only checked when registering. */
public record Credentials(
    @NotNull @Email String email,
    @NotNull @Size(min = 8, max = 72) String password) {} // BCrypt handles at most 72 bytes
