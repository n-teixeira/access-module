package com.access.module.security.abac;

import java.util.List;
import java.util.Map;

import com.access.module.security.iam.Effect;
import com.access.module.security.iam.IamPolicyDocument;
import com.access.module.security.iam.PolicyStatement;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PolicyEvaluationServiceTest {

    private final PolicyEvaluationService svc = new PolicyEvaluationService();

    @Test
    void allowWhenStatementMatches() {
        var doc = new IamPolicyDocument(
                IamPolicyDocument.CURRENT_VERSION,
                List.of(new PolicyStatement(
                        Effect.ALLOW,
                        List.of("order:Read"),
                        List.of("order:*"),
                        null)));
        var ctx = AccessEvaluationContext.minimal("u1", "order:1", "order:Read");
        assertThat(svc.isAllowed(doc, ctx)).isTrue();
    }

    @Test
    void denyWinsOverAllow() {
        var doc = new IamPolicyDocument(
                IamPolicyDocument.CURRENT_VERSION,
                List.of(
                        new PolicyStatement(Effect.ALLOW, List.of("order:Read"), List.of("order:*"), null),
                        new PolicyStatement(Effect.DENY, List.of("order:Read"), List.of("order:blocked/*"), null)));
        var ctx = new AccessEvaluationContext(
                "u1", Map.of(), "order:blocked/1", "order:Read", Map.of());
        assertThat(svc.isAllowed(doc, ctx)).isFalse();
    }

    @Test
    void globTreatsSpecialCharsAsLiteral() {
        var doc = new IamPolicyDocument(
                IamPolicyDocument.CURRENT_VERSION,
                List.of(new PolicyStatement(
                        Effect.ALLOW,
                        List.of("x:Read"),
                        List.of("res:(special)*"),
                        null)));
        var ctx = AccessEvaluationContext.minimal("u1", "res:(special)tail", "x:Read");
        assertThat(svc.isAllowed(doc, ctx)).isTrue();
    }

    @Test
    void unknownConditionOperatorFailsClosed() {
        var doc = new IamPolicyDocument(
                IamPolicyDocument.CURRENT_VERSION,
                List.of(new PolicyStatement(
                        Effect.ALLOW,
                        List.of("order:Read"),
                        List.of("order:*"),
                        Map.of("StringLike", Map.of("access:SubjectAttribute/x", "y")))));
        var ctx = AccessEvaluationContext.minimal("u1", "order:1", "order:Read");
        assertThat(svc.isAllowed(doc, ctx)).isFalse();
    }

    @Test
    void stringEqualsCondition() {
        var doc = new IamPolicyDocument(
                IamPolicyDocument.CURRENT_VERSION,
                List.of(new PolicyStatement(
                        Effect.ALLOW,
                        List.of("order:Write"),
                        List.of("order:*"),
                        Map.of("StringEquals", Map.of("access:SubjectAttribute/department", "sales")))));
        var ok = new AccessEvaluationContext(
                "u1", Map.of("department", "sales"), "order:1", "order:Write", Map.of());
        var bad = new AccessEvaluationContext(
                "u1", Map.of("department", "hr"), "order:1", "order:Write", Map.of());
        assertThat(svc.isAllowed(doc, ok)).isTrue();
        assertThat(svc.isAllowed(doc, bad)).isFalse();
    }
}
