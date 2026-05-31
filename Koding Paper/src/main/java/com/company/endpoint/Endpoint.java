package com.company.endpoint;


import com.company.service.MainApplicationService;
import com.company.soapStubs.constant.WsConstant;
import com.company.soapStubs.dto.GetListUmurByNamaRequest;
import com.company.soapStubs.dto.GetListUmurByNamaResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@org.springframework.ws.server.endpoint.annotation.Endpoint
public class Endpoint {
    @Autowired
    MainApplicationService mainApplicationsService;


    @PayloadRoot(namespace = WsConstant.NAMESPACE_URI, localPart = WsConstant.GetListUmurByNamaRequest)
    @ResponsePayload
    GetListUmurByNamaResponse response(@RequestPayload GetListUmurByNamaRequest request) {
        return mainApplicationsService.response(request);
    }
//
}
