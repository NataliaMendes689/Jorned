package com.alura.reservasalas.cache;

import com.alura.reservasalas.dto.SalaResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

public record PaginaSalaCache(
        List<SalaResponse> content,
        int page,
        int size,
        long totalElements) {

    public static PaginaSalaCache from(Page<SalaResponse> pageResult) {
        return new PaginaSalaCache(
                List.copyOf(pageResult.getContent()),
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements());
    }

    public Page<SalaResponse> toPage() {
        int safeSize = Math.max(1, size);
        return new PageImpl<>(content, PageRequest.of(page, safeSize), totalElements);
    }
}
