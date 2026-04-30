package be.kuleuven.distributedsystems.cloud.auth;

import be.kuleuven.distributedsystems.cloud.entities.User;
import com.auth0.jwt.JWT;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    @Value("${logger.security.enabled}")
    private boolean LOGGER;

    private User currentUser;
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        // TODO: (level 1) decode Identity Token and assign correct email and role
        // URIs restricted to manager roles
        List<String> managerURIs = new ArrayList<>();
        managerURIs.add("/api/getBestCustomers");
        managerURIs.add("/api/getAllBookings");

        // Remove "Bearer" from the start of token and decode the token
        String jwtToken = request.getHeader("Authorization").substring(7);
        DecodedJWT jwtDecoded = JWT.decode(jwtToken);

        // Set role to either manager or normal user
        String role = jwtDecoded.getClaim("role").asString();
        role = (role == null? "" : role);

        // Get email and create user for the session
        var user = new User(jwtDecoded.getClaim("email").asString(), role);
        setCurrentUser(user);

        // check access for the user making the request
        boolean restricted = false;
        if(!currentUser.isManager()) {
            for( String uri : managerURIs) {
                restricted = request.getRequestURI().equals(uri) || restricted;
            }
        }

        FirebaseAuthentication firebaseAuthentication = new FirebaseAuthentication(user);
        firebaseAuthentication.setAuthenticated(!restricted);
        SecurityContext context = SecurityContextHolder.getContext();
        context.setAuthentication(new FirebaseAuthentication(user));

        if(LOGGER) {
            System.out.println("~~~~~SecurityContext~~~~~");
            System.out.println("jwt : " + jwtToken);
            System.out.println("decoded jwt : " + jwtDecoded.toString());
            System.out.println("Email : " + user.getEmail());
            System.out.println("Role : " + user.getRole());
            System.out.println("Restricted : " + restricted);
            System.out.println("~~~~~~~~~~~~~~~~~~~~~~~~~");
        }
        if(firebaseAuthentication.authenticated)
            filterChain.doFilter(request, response);
        else
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith("/api");
    }

    private void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public User getCurrentUser(User user) {
        return this.currentUser;
    }

    private static class FirebaseAuthentication implements Authentication {
        private final User user;
        private boolean authenticated = true;

        FirebaseAuthentication(User user) {
            this.user = user;

        }

        @Override
        public Collection<? extends GrantedAuthority> getAuthorities() {
            if (user.isManager()) {
                return List.of(new SimpleGrantedAuthority("manager"));
            } else {
                return new ArrayList<>();
            }
        }

        @Override
        public Object getCredentials() {
            return null;
        }

        @Override
        public Object getDetails() {
            return null;
        }

        @Override
        public User getPrincipal() {
            return this.user;
        }

        @Override
        public boolean isAuthenticated() {
            return this.authenticated;
        }

        @Override
        public void setAuthenticated(boolean b) throws IllegalArgumentException {
            this.authenticated = b;
        }

        @Override
        public String getName() {
            return null;
        }
    }
}

