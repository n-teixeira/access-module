package com.access.module.integration.keycloak;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import com.access.module.config.KeycloakProperties;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class KeycloakAdminService {

    private static final Logger log = LoggerFactory.getLogger(KeycloakAdminService.class);

    private final KeycloakProperties props;

    public KeycloakAdminService(KeycloakProperties props) {
        this.props = props;
    }

    public List<RoleInfo> listRealmRoles() {
        try (Keycloak keycloak = buildClient()) {
            RealmResource realm = keycloak.realm(props.realm());
            return realm.roles().list().stream()
                    .map(r -> new RoleInfo(r.getName(), r.getDescription()))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Keycloak Admin indisponível: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private Keycloak buildClient() {
        return KeycloakBuilder.builder()
                .serverUrl(trimSlash(props.serverUrl()))
                .realm(props.realm())
                .clientId(props.adminClientId())
                .clientSecret(props.adminClientSecret())
                .grantType(org.keycloak.OAuth2Constants.CLIENT_CREDENTIALS)
                .build();
    }

    private static String trimSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public record RoleInfo(String name, String description) {}
}
