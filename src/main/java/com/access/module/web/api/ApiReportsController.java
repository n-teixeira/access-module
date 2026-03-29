package com.access.module.web.api;

import java.util.Map;

import com.access.module.security.abac.JwtAccessContextBuilder;
import com.access.module.security.abac.PolicyEvaluationService;
import com.access.module.security.abac.ResourcePolicyRegistry;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ApiReportsController {

    private final JwtAccessContextBuilder contextBuilder;
    private final PolicyEvaluationService policyEvaluation;
    private final ResourcePolicyRegistry policyRegistry;

    public ApiReportsController(
            JwtAccessContextBuilder contextBuilder,
            PolicyEvaluationService policyEvaluation,
            ResourcePolicyRegistry policyRegistry) {
        this.contextBuilder = contextBuilder;
        this.policyEvaluation = policyEvaluation;
        this.policyRegistry = policyRegistry;
    }

    @GetMapping("/summary")
    public Map<String, String> summary(@AuthenticationPrincipal Jwt jwt) {
        var ctx = contextBuilder.build(jwt, "report:summary", "report:Read");
        var policy = policyRegistry.get("reports");
        if (policy == null || !policyEvaluation.isAllowed(policy, ctx)) {
            throw new AccessDeniedException("Sem permissão para relatórios.");
        }
        return Map.of("summary", "Métricas agregadas (exemplo ABAC/IAM).");
    }
}
