package com.lifetrack.gms.util;

import com.lifetrack.gms.common.dto.request.FilterCriteria;
import com.lifetrack.gms.common.dto.request.FilterOperator;
import com.lifetrack.gms.common.dto.request.SearchRequestDto;
import com.lifetrack.gms.exception.BadRequestException;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SpecificationBuilderUtil {

    private SpecificationBuilderUtil() {
    }

    public static <T> Specification<T> build(SearchRequestDto request, Set<String> allowedFilterFields) {
        if (request == null) throw new BadRequestException("Search request is required");
        if (allowedFilterFields == null) throw new BadRequestException("Filter field allowlist is required");
        if (request.getFilters().size() > 20) throw new BadRequestException("At most 20 filters are allowed");
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            for (FilterCriteria filter : request.getFilters()) {
                if (filter == null) throw new BadRequestException("Filter is required");
                String field = filter.getField();
                Object value = filter.getValue();
                FilterOperator operator = filter.getOperator();
                if (field == null || !allowedFilterFields.contains(field)) {
                    throw new BadRequestException("Unsupported filter field");
                }
                if (operator == null || value == null) {
                    throw new BadRequestException("Filter operator and value are required");
                }
                if (value instanceof String text && text.length() > 256) throw new BadRequestException("Filter value is too long");
                Path<?> path = root.get(field);
                Class<?> fieldType = path.getJavaType();
                if (operator == FilterOperator.LIKE && !CharSequence.class.isAssignableFrom(fieldType)) {
                    throw new BadRequestException("LIKE is supported only for text fields");
                }

                switch (operator) {
                    case EQUALS -> predicates.add(criteriaBuilder.equal(path, requireType(fieldType, value)));
                    case NOT_EQUALS -> predicates.add(criteriaBuilder.notEqual(path, requireType(fieldType, value)));
                    case GREATER_THAN -> predicates.add(criteriaBuilder.greaterThan(path.as(Comparable.class), requireComparable(fieldType, value)));
                    case LESS_THAN -> predicates.add(criteriaBuilder.lessThan(path.as(Comparable.class), requireComparable(fieldType, value)));
                    case LIKE -> {
                        String text = value.toString().toLowerCase(java.util.Locale.ROOT)
                                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                        predicates.add(criteriaBuilder.like(criteriaBuilder.lower(path.as(String.class)), "%" + text + "%", '\\'));
                    }
                    case IN -> {
                        if (!(value instanceof List<?> values) || values.isEmpty() || values.size() > 100) {
                            throw new BadRequestException("IN requires a non-empty list of values");
                        }
                        predicates.add(path.in(values.stream().map(v -> requireType(fieldType, v)).toList()));
                    }
                    case BETWEEN -> {
                        if (!(value instanceof List<?> values) || values.size() != 2
                                || !(values.get(0) instanceof Comparable<?>)
                                || !(values.get(1) instanceof Comparable<?>)) {
                            throw new BadRequestException("BETWEEN requires exactly 2 values");
                        }
                        predicates.add(criteriaBuilder.between(path.as(Comparable.class),
                                requireComparable(fieldType, values.get(0)), requireComparable(fieldType, values.get(1))));
                    }
                    default -> throw new BadRequestException("Unsupported operator");
                }
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    @SuppressWarnings("rawtypes")
    private static Comparable requireComparable(Class<?> fieldType, Object value) {
        if (value instanceof Comparable comparable && boxed(fieldType).isInstance(value)) return comparable;
        throw new BadRequestException("Comparison filter value must be comparable");
    }

    private static Object requireType(Class<?> fieldType, Object value) {
        if (value != null && boxed(fieldType).isInstance(value)) return value;
        throw new BadRequestException("Filter value does not match the field type");
    }

    private static Class<?> boxed(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == boolean.class) return Boolean.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        return type;
    }
}
