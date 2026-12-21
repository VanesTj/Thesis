package com.company.soapStubs.dto;

import com.company.soapStubs.constant.WsConstant;
import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.*;


@Setter
@Getter

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "")
@XmlRootElement(name = WsConstant.ExperimentPaperRequest)
public class ExperimentPaperRequest {
    @XmlElement(required = true)
    private String nama;
}
