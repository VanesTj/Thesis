package com.company.soapStubs.dto;

import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import java.util.List;


@Setter
@Getter

@XmlAccessorType(XmlAccessType.FIELD)
public class ExperimentPaperOutputSchema {
    private List<String> hasil;

}
