package com.example.psa.config;

import com.example.psa.security.JwtUtil.TokenClaims;
import com.example.psa.security.RlsContext;
import org.springframework.jdbc.datasource.DelegatingDataSource;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Tells Postgres who is asking, every time a connection is taken from the pool: sets app.user_id
 * (signed-in user, or empty) and app.system ('on' inside RlsContext.asSystem). The Row Level
 * Security policies (V17) read these. Both are always overwritten, so a pooled connection never
 * carries the previous user's identity.
 */
public class RlsDataSource extends DelegatingDataSource {
    private static final String SET_CONTEXT =
            "select set_config('app.user_id', ?, false), set_config('app.system', ?, false)";

    public RlsDataSource(DataSource target) {
        super(target);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return withContext(super.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return withContext(super.getConnection(username, password));
    }

    private static Connection withContext(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SET_CONTEXT)) {
            ps.setString(1, currentUserId());
            ps.setString(2, RlsContext.isSystem() ? "on" : "");
            ps.execute();
        } catch (SQLException e) {
            con.close();
            throw e;
        }
        return con;
    }

    private static String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TokenClaims claims && claims.userId() != null) {
            return claims.userId().toString();
        }
        return "";
    }
}
