package com.access.module.security.abac;

import java.util.Collections;
import java.util.Map;

/**
 * Contexto ABAC: atributos do sujeito (claims Keycloak), recurso e ambiente para avaliação de políticas.
 */
public record AccessEvaluationContext(
        String subjectId,
        Map<String, String> subjectAttributes,
        String resource,
        String action,
        Map<String, String> environment
) {
    public AccessEvaluationContext {
        subjectAttributes = subjectAttributes != null ? Map.copyOf(subjectAttributes) : Map.of();
        environment = environment != null ? Map.copyOf(environment) : Map.of();
    }

    public static AccessEvaluationContext minimal(String subjectId, String resource, String action) {
        return new AccessEvaluationContext(subjectId, Collections.emptyMap(), resource, action, Collections.emptyMap());
    }
}
