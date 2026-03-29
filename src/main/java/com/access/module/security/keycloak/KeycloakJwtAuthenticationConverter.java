package com.access.module.security.keycloak;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String REALM_ACCESS = "realm_access";
    private static final String RESOURCE_ACCESS = "resource_access";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Set<GrantedAuthority> result = new LinkedHashSet<>();
        Map<String, Object> realmAccess = jwt.getClaim(REALM_ACCESS);
        addRoles(result, realmAccess);
        Map<String, Object> resourceAccess = jwt.getClaim(RESOURCE_ACCESS);
        if (resourceAccess != null) {
            for (Object client : resourceAccess.values()) {
                if (client instanceof Map<?, ?> m) {
                    addRoles(result, m);
                }
            }
        }
        return result;
    }

    private void addRoles(Collection<GrantedAuthority> result, Map<?, ?> map) {
        if (map == null) {
            return;
        }
        Object rolesObj = map.get("roles");
        if (!(rolesObj instanceof List<?> roles)) {
            return;
        }
        for (Object r : roles) {
            if (r != null) {
                result.add(new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase(Locale.ROOT)));
            }
        }
    }
}
