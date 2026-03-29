package com.access.module.security.abac;

import java.util.Map;

import com.access.module.security.iam.ClasspathPolicyLoader;
import com.access.module.security.iam.IamPolicyDocument;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

/**
 * Registro de políticas IAM por recurso lógico (carregadas do classpath).
 */
@Component
public class ResourcePolicyRegistry {

    private final ClasspathPolicyLoader loader;
    private Map<String, IamPolicyDocument> policies = Map.of();

    public ResourcePolicyRegistry(ClasspathPolicyLoader loader) {
        this.loader = loader;
    }

    @PostConstruct
    void load() {
        policies = Map.of(
                "orders", loader.load("policies/orders-policy.json"),
                "reports", loader.load("policies/reports-policy.json"));
    }

    public IamPolicyDocument get(String key) {
        return policies.get(key);
    }
}
