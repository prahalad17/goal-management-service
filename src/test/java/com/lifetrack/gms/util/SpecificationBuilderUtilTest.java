package com.lifetrack.gms.util;

import com.lifetrack.gms.common.dto.request.FilterCriteria;
import com.lifetrack.gms.common.dto.request.FilterOperator;
import com.lifetrack.gms.common.dto.request.SearchRequestDto;
import com.lifetrack.gms.exception.BadRequestException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class SpecificationBuilderUtilTest {

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void rejectsUnallowlistedFilterBeforeBuildingJpaPath() {
        SearchRequestDto request = new SearchRequestDto(0, 10, List.of(),
                List.of(new FilterCriteria("password", FilterOperator.EQUALS, "secret")));
        Root root = mock(Root.class);
        CriteriaQuery query = mock(CriteriaQuery.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);

        assertThatThrownBy(() -> SpecificationBuilderUtil.build(request, Set.of("displayName"))
                .toPredicate(root, query, criteriaBuilder))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(root, criteriaBuilder);
    }
}
