package com.company.model.restGenericResponse;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RestGenericResponse {
    private RestErrorSchema errorSchema;
    private Object responseData;
}
