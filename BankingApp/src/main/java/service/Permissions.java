package service;

import exception.UnauthorizedException;

final class Permissions {
    private Permissions() { }

    static void requireEmployee(AuthContext ctx) {
        if (ctx == null || ctx.userId() <= 0 || ctx.role() != Role.EMPLOYEE) {
            throw new UnauthorizedException("This action is restricted to bank employees.");
        }
    }

    static void requireCustomer(AuthContext ctx) {
        if (ctx == null || ctx.userId() <= 0 || ctx.role() != Role.CUSTOMER) {
            throw new UnauthorizedException("This action is restricted to bank customers.");
        }
    }

    static void requireAccountAccess(AuthContext ctx, int customerId) {
        requireAuthenticated(ctx);
        if (ctx.role() == Role.CUSTOMER && ctx.userId() != customerId) {
            throw new UnauthorizedException("Customers may only access their own accounts.");
        }
    }

    static void requireAuthenticated(AuthContext ctx) {
        if (ctx == null || ctx.userId() <= 0 || ctx.role() == null) {
            throw new UnauthorizedException("You must be logged in to access this information.");
        }
    }
}