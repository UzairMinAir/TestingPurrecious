package com.purrecious.api.security;

public record ApiPrincipal(long id, String role, String accessLevel) {}
