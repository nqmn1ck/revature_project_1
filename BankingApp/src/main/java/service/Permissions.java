package service;

import exception.UnauthorizedException;

final class Permissions {
    private Permissions() { }

    static void requireEmployee(AuthContext ctx) {
        if (ctx == null || ctx.role() != Role.EMPLOYEE) {
            throw new UnauthorizedException("This action is restricted to bank employees.");
        }
    }
}
