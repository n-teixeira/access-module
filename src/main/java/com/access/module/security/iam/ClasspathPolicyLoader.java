package com.access.module.security.iam;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class ClasspathPolicyLoader {

    private final ObjectMapper objectMapper;

    public ClasspathPolicyLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public IamPolicyDocument load(String classpathLocation) {
        var res = new ClassPathResource(classpathLocation);
        try (var in = res.getInputStream()) {
            return objectMapper.readValue(in.readAllBytes(), IamPolicyDocument.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String loadRaw(String classpathLocation) {
        var res = new ClassPathResource(classpathLocation);
        try (var in = res.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
