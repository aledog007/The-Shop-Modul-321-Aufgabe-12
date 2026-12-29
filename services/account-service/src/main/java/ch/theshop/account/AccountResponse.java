package ch.theshop.account;

/** Answer of register, without the password hash. */
public record AccountResponse(Long id, String email) {}
