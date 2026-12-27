package com.lifetrack.gms.common.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SortCriteria {

    private String field;
    private SortDirection direction = SortDirection.ASC;

    public SortDirection getDirection() {
        return direction == null ? SortDirection.ASC : direction;
    }
}
