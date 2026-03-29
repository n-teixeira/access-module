package com.access.module.web.api;

import java.util.List;
import java.util.Map;

import com.access.module.security.abac.JwtAccessContextBuilder;
import com.access.module.security.abac.PolicyEvaluationService;
import com.access.module.security.abac.ResourcePolicyRegistry;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class ApiOrdersController {

    private final JwtAccessContextBuilder contextBuilder;
    private final PolicyEvaluationService policyEvaluation;
    private final ResourcePolicyRegistry policyRegistry;

    public ApiOrdersController(
            JwtAccessContextBuilder contextBuilder,
            PolicyEvaluationService policyEvaluation,
            ResourcePolicyRegistry policyRegistry) {
        this.contextBuilder = contextBuilder;
        this.policyEvaluation = policyEvaluation;
        this.policyRegistry = policyRegistry;
    }

    @GetMapping
    public Map<String, Object> list(@AuthenticationPrincipal Jwt jwt) {
        var ctx = contextBuilder.build(jwt, "order:list", "order:List");
        require(ctx);
        return Map.of("orders", List.of(
                Map.of("id", "100", "title", "Pedido A"),
                Map.of("id", "blocked/1", "title", "Bloqueado (política Deny em order:blocked/*)")));
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        var ctx = contextBuilder.build(jwt, "order:" + id, "order:Read");
        require(ctx);
        return Map.of("id", id, "detail", "Detalhe do pedido " + id);
    }

    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> write(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        var ctx = contextBuilder.build(jwt, "order:" + id, "order:Write");
        require(ctx);
        return Map.of("status", "created", "id", id);
    }

    private void require(com.access.module.security.abac.AccessEvaluationContext ctx) {
        var policy = policyRegistry.get("orders");
        if (policy == null || !policyEvaluation.isAllowed(policy, ctx)) {
            throw new AccessDeniedException("Política IAM/ABAC não permite esta ação no recurso.");
        }
    }
}
