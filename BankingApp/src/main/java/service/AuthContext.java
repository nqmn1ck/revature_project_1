package service;

/** Who is logged in. The presentation layer creates this after a successful login. */
public record AuthContext(int userId, Role role) { }
