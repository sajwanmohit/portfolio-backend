package com.mohit.portfolio_backend.filter;

import java.util.UUID;

public record PortfolioPrincipal(Long userId, UUID centralSubject, String username) {
}
