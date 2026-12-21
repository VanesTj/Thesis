package com.company.soapStubs.dto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class RagExperimentSample {

    private String sampleId;

    private String userInput;

    private String baselineResponse;

    private String ragResponse;

    private List<String> baselineContexts;

    private List<String> retrievedContexts;

    private String reference;

}