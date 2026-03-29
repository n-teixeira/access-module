package com.access.module.security.iam;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Documento de política no estilo AWS IAM (subset): Version, Statement com Effect, Action, Resource, Condition.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record IamPolicyDocument(
        @JsonProperty("Version") String version,
        @JsonProperty("Statement") List<PolicyStatement> statement
) {

    public static final String CURRENT_VERSION = "2012-10-17";

    public IamPolicyDocument {
        if (version == null) {
            version = CURRENT_VERSION;
        }
        if (statement == null) {
            statement = List.of();
        }
    }
}
