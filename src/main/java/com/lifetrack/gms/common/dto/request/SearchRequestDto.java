package com.lifetrack.gms.common.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SearchRequestDto {

    @Min(0)
    private Integer page = 0;
    @Min(1)
    @Max(100)
    private Integer size = 10;
    @Size(max = 5)
    private List<SortCriteria> sort;
    @Size(max = 20)
    private List<FilterCriteria> filters;

    public Integer getPage() {
        return page == null ? 0 : page;
    }

    public Integer getSize() {
        return size == null ? 10 : size;
    }

    public List<SortCriteria> getSort() {
        return sort == null ? new ArrayList<>() : sort;
    }

    public List<FilterCriteria> getFilters() {
        return filters == null ? new ArrayList<>() : filters;
    }
}
