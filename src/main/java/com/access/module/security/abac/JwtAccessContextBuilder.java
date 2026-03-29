package com.access.module.security.abac;

import java.util.HashMap;
import java.util.Map;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Monta atributos ABAC a partir de claims do token (ex.: department, region via protocol mappers no Keycloak).
 */
@Component
public class JwtAccessContextBuilder {

    public AccessEvaluationContext build(Jwt jwt, String resource, String action) {
        Map<String, String> attrs = new HashMap<>();
        putIfString(attrs, "department", jwt.getClaimAsString("department"));
        putIfString(attrs, "region", jwt.getClaimAsString("region"));
        putIfString(attrs, "email", jwt.getClaimAsString("email"));
        String sub = jwt.getSubject();
        return new AccessEvaluationContext(sub, attrs, resource, action, Map.of());
    }

    private void putIfString(Map<String, String> attrs, String key, String value) {
        if (value != null && !value.isBlank()) {
            attrs.put(key, value);
        }
    }
}
