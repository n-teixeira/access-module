package com.access.module.security.iam;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum Effect {
    @JsonProperty("Allow")
    ALLOW,
    @JsonProperty("Deny")
    DENY
}
