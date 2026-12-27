package com.lifetrack.gms.util;

import com.lifetrack.gms.common.dto.request.SearchRequestDto;
import com.lifetrack.gms.common.dto.request.SortCriteria;
import com.lifetrack.gms.exception.BadRequestException;
import org.springframework.data.domain.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;


public final class PageableBuilderUtil {
    private PageableBuilderUtil() {}


    public static Pageable build(SearchRequestDto request, Set<String> allowedSortFields) {
        if (request == null) throw new BadRequestException("Search request is required");
        if (allowedSortFields == null) throw new BadRequestException("Sort field allowlist is required");
        if (request.getPage() < 0) throw new BadRequestException("Page must be zero or greater");
        if (request.getSize() < 1 || request.getSize() > 100) {
            throw new BadRequestException("Page size must be between 1 and 100");
        }
        if ((long) request.getPage() * request.getSize() > 1_000_000L) {
            throw new BadRequestException("Page offset is too large");
        }

        List<Sort.Order> orders = new ArrayList<>();

        if (request.getSort().size() > 5) throw new BadRequestException("At most 5 sort fields are allowed");
        Set<String> seen = new HashSet<>();
        for (SortCriteria sort : request.getSort()) {
            if (sort == null || sort.getField() == null || !allowedSortFields.contains(sort.getField())) {
                throw new BadRequestException("Unsupported sort field");
            }
            if (!seen.add(sort.getField())) throw new BadRequestException("Duplicate sort field");
            Sort.Direction direction =
                    Sort.Direction.fromString(sort.getDirection().name());

            orders.add(new Sort.Order(direction, sort.getField()));
        }

        Sort sort = orders.isEmpty()
                ? (allowedSortFields.isEmpty() ? Sort.unsorted() : Sort.by(allowedSortFields.stream().sorted().findFirst().orElseThrow()))
                : Sort.by(orders);

        return PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );
    }
}
