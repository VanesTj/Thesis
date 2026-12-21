package com.company.soapStubs.dto;

import com.company.soapStubs.constant.WsConstant;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import javax.xml.bind.annotation.*;
import java.util.List;


@Setter
@Getter
@Data
public class ReportRequest  {

    private String title;
    private String fileName;

    private List<String> headers;

    private List<List<Object>> rows;

}