package com.company.soapStubs.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class RagExperimentResponse {

    private String sampleId;

    private List<String> ingredients;

    private Map<String, Object> baseline;

    private Map<String, Object> proposedRag;

}