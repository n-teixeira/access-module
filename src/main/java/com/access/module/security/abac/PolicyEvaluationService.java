package com.access.module.security.abac;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import com.access.module.security.iam.Effect;
import com.access.module.security.iam.IamPolicyDocument;
import com.access.module.security.iam.PolicyStatement;

import org.springframework.stereotype.Service;

/**
 * Avalia documentos IAM: negação explícita ganha de permit (estilo AWS). Conditions simples: StringEquals em atributos do sujeito.
 */
@Service
public class PolicyEvaluationService {

    public boolean isAllowed(IamPolicyDocument policy, AccessEvaluationContext ctx) {
        if (policy == null || policy.statement() == null || policy.statement().isEmpty()) {
            return false;
        }
        Boolean explicitDeny = null;
        Boolean explicitAllow = null;
        for (PolicyStatement st : policy.statement()) {
            if (!matchesAction(st, ctx.action()) || !matchesResource(st, ctx.resource())) {
                continue;
            }
            if (!matchesConditions(st, ctx)) {
                continue;
            }
            if (st.effect() == Effect.DENY) {
                explicitDeny = true;
            } else if (st.effect() == Effect.ALLOW) {
                explicitAllow = true;
            }
        }
        if (Boolean.TRUE.equals(explicitDeny)) {
            return false;
        }
        return Boolean.TRUE.equals(explicitAllow);
    }

    private boolean matchesAction(PolicyStatement st, String action) {
        if (st.action() == null || st.action().isEmpty()) {
            return false;
        }
        String a = action == null ? "" : action;
        return st.action().stream().anyMatch(pattern -> matchWildcard(pattern, a));
    }

    private boolean matchesResource(PolicyStatement st, String resource) {
        if (st.resource() == null || st.resource().isEmpty()) {
            return false;
        }
        String r = resource == null ? "" : resource;
        return st.resource().stream().anyMatch(pattern -> matchWildcard(pattern, r));
    }

    /**
     * Glob estilo IAM (só {@code *}). Literais são escapados para regex — evita injeção de regex e ReDoS por padrões maliciosos.
     */
    private boolean matchWildcard(String pattern, String value) {
        if ("*".equals(pattern)) {
            return true;
        }
        if (!pattern.contains("*")) {
            return pattern.equals(value);
        }
        String[] parts = pattern.split("\\*", -1);
        StringBuilder sb = new StringBuilder("^");
        for (int i = 0; i < parts.length; i++) {
            sb.append(Pattern.quote(parts[i]));
            if (i < parts.length - 1) {
                sb.append(".*");
            }
        }
        sb.append("$");
        return Pattern.compile(sb.toString()).matcher(value).matches();
    }

    private boolean matchesConditions(PolicyStatement st, AccessEvaluationContext ctx) {
        Map<String, Map<String, String>> cond = st.condition();
        if (cond == null || cond.isEmpty()) {
            return true;
        }
        // Operadores não suportados: negação explícita (fail-closed), evita “abrir” política por JSON ignorado.
        if (cond.size() != 1 || !cond.containsKey("StringEquals")) {
            return false;
        }
        Map<String, String> stringEquals = cond.get("StringEquals");
        if (stringEquals == null || stringEquals.isEmpty()) {
            return true;
        }
        for (Map.Entry<String, String> e : stringEquals.entrySet()) {
            String key = e.getKey();
            String expected = e.getValue();
            String actual = resolveAttribute(key, ctx);
            if (actual == null || !actual.equals(expected)) {
                return false;
            }
        }
        return true;
    }

    private String resolveAttribute(String key, AccessEvaluationContext ctx) {
        if (key.startsWith("access:SubjectAttribute/")) {
            String attr = key.substring("access:SubjectAttribute/".length());
            return ctx.subjectAttributes().get(attr);
        }
        return ctx.subjectAttributes().get(key);
    }

    public Optional<IamPolicyDocument> mergePolicies(List<IamPolicyDocument> policies) {
        if (policies == null || policies.isEmpty()) {
            return Optional.empty();
        }
        List<PolicyStatement> all = policies.stream()
                .filter(p -> p != null && p.statement() != null)
                .flatMap(p -> p.statement().stream())
                .toList();
        return Optional.of(new IamPolicyDocument(IamPolicyDocument.CURRENT_VERSION, all));
    }

    public static String normalizeAction(String resourceType, String verb) {
        return (resourceType + ":" + verb).toLowerCase(Locale.ROOT);
    }
}
