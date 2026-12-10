package com.bengkel.inventory.desktop.dto;

import java.util.List;

public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages, String sort) {
}
