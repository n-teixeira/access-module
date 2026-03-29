package com.access.module.security.keycloak;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class KeycloakOidcUserService extends OidcUserService {

    private static final String REALM_ACCESS = "realm_access";
    private static final String RESOURCE_ACCESS = "resource_access";

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser user = super.loadUser(userRequest);
        Set<GrantedAuthority> mapped = new HashSet<>(user.getAuthorities());
        Map<String, Object> claims = user.getIdToken().getClaims();
        Object realmAccess = claims.get(REALM_ACCESS);
        addRoles(mapped, realmAccess);
        Object resourceAccess = claims.get(RESOURCE_ACCESS);
        if (resourceAccess instanceof Map<?, ?> rm) {
            for (Object v : rm.values()) {
                addRoles(mapped, v);
            }
        }
        return new DefaultOidcUser(mapped, user.getIdToken(), user.getUserInfo(), "preferred_username");
    }

    @SuppressWarnings("unchecked")
    private void addRoles(Collection<GrantedAuthority> out, Object node) {
        if (!(node instanceof Map<?, ?> map)) {
            return;
        }
        Object rolesObj = map.get("roles");
        if (!(rolesObj instanceof List<?> roles)) {
            return;
        }
        for (Object r : roles) {
            if (r != null) {
                out.add(new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase(Locale.ROOT)));
            }
        }
    }
}
