package com.company.soapStubs.dto;

import com.company.soapStubs.constant.WsConstant;
import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlRootElement;
import javax.xml.bind.annotation.XmlType;


@Setter
@Getter

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "")
@XmlRootElement(name = WsConstant.GetListUmurByNamaResponse)
public class GetListUmurByNamaResponse {
    private ErrorSchema ErrorSchema;
    private GetListUmurByNamaOutputSchema OutputSchema;
}
