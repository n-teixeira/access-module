package com.access.module.web.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class ApiMeController {

    @GetMapping
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        // Map.of não aceita valores null — alguns tokens podem omitir realm_access/resource_access.
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("subject", jwt.getSubject());
        body.put("preferredUsername", jwt.getClaimAsString("preferred_username"));
        if (jwt.hasClaim("realm_access")) {
            body.put("realmRoles", jwt.getClaim("realm_access"));
        }
        if (jwt.hasClaim("resource_access")) {
            body.put("resourceAccess", jwt.getClaim("resource_access"));
        }
        return body;
    }
}
