package com.company.soapStubs.dto;

import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;


@Setter
@Getter

@XmlAccessorType(XmlAccessType.FIELD)
public class GetListUmurByNamaOutputSchema {
    private String nama;
    private Integer umur;

}
