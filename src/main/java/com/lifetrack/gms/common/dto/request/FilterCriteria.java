package com.lifetrack.gms.common.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FilterCriteria {
    private String field;
    private FilterOperator operator = FilterOperator.EQUALS;
    private Object value;
}
