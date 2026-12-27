package com.lifetrack.gms.util;

import com.lifetrack.gms.common.dto.request.SearchRequestDto;
import com.lifetrack.gms.common.dto.request.SortCriteria;
import com.lifetrack.gms.common.dto.request.SortDirection;
import com.lifetrack.gms.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageableBuilderUtilTest {

    @Test
    void appliesAllowlistedSortAndPaging() {
        SearchRequestDto request = new SearchRequestDto(0, 25,
                List.of(new SortCriteria("createdAt", SortDirection.DESC)), List.of());

        var pageable = PageableBuilderUtil.build(request, Set.of("createdAt", "name"));

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(25);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection().name()).isEqualTo("DESC");
    }

    @Test
    void rejectsUnallowlistedSortFields() {
        SearchRequestDto request = new SearchRequestDto(0, 10,
                List.of(new SortCriteria("password", SortDirection.ASC)), List.of());

        assertThatThrownBy(() -> PageableBuilderUtil.build(request, Set.of("createdAt")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsOversizedPages() {
        SearchRequestDto request = new SearchRequestDto(0, 101, List.of(), List.of());

        assertThatThrownBy(() -> PageableBuilderUtil.build(request, Set.of()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void appliesStableDefaultSort() {
        var pageable = PageableBuilderUtil.build(new SearchRequestDto(0, 10, List.of(), List.of()), Set.of("name", "id"));
        assertThat(pageable.getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void rejectsDuplicateSortAndExcessiveOffset() {
        SearchRequestDto duplicate = new SearchRequestDto(0, 10,
                List.of(new SortCriteria("name", SortDirection.ASC), new SortCriteria("name", SortDirection.DESC)), List.of());
        assertThatThrownBy(() -> PageableBuilderUtil.build(duplicate, Set.of("name")))
                .isInstanceOf(BadRequestException.class);
        SearchRequestDto deep = new SearchRequestDto(100_001, 10, List.of(), List.of());
        assertThatThrownBy(() -> PageableBuilderUtil.build(deep, Set.of("id")))
                .isInstanceOf(BadRequestException.class);
    }
}
