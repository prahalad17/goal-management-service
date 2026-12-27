package com.lifetrack.gms.util;

import com.lifetrack.gms.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class GmsPaging {
    private GmsPaging() { }

    public static Pageable build(int page, int size) {
        if (page < 0) throw new BadRequestException("Page must be zero or greater");
        if (size < 1 || size > 100) throw new BadRequestException("Page size must be between 1 and 100");
        if ((long) page * size > 1_000_000L) throw new BadRequestException("Page offset is too large");
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
