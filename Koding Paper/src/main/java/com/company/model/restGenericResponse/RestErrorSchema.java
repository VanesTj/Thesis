package com.company.model.restGenericResponse;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RestErrorSchema {
    private String errorCode;
    private String errorMessage;
}
