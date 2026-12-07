package ch.ssgn.clubmanager.backend.security;

/**
 * Shared claim names used in access and refresh tokens.
 */
public final class JwtClaimNames {

    public static final String TYPE = "type";
    public static final String USER_ID = "userId";
    public static final String ROLE = "role";
    public static final String JTI = "jti";
    public static final String USER_FULL_NAME = "userFullName";

    private JwtClaimNames() {}
}
