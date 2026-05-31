package com.company.soapStubs.dto;

import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;


@Setter
@Getter

@XmlAccessorType(XmlAccessType.FIELD)
public class ErrorSchema {
    @XmlElement(required = true)
    private String errorCode;

    @XmlElement(required = true)
    private String errorMessage;
}
