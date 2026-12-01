package service;

/** Who is logged in. */
public record AuthContext(int userId, Role role) { }