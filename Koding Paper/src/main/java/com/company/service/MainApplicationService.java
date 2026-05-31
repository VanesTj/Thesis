package com.company.service;

import com.company.model.Entity.IdentitasEntity;
import com.company.model.Repository.IdentitasRepository;
import com.company.soapStubs.dto.*;
import com.company.util.ResponseHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MainApplicationService {
    @Autowired
    ResponseHelper responseHelper;
    @Autowired
    IdentitasRepository identitasRepository;

    public GetListUmurByNamaResponse response(GetListUmurByNamaRequest request) {
        GetListUmurByNamaResponse response = new GetListUmurByNamaResponse();
        GetListUmurByNamaOutputSchema outputSchema = new GetListUmurByNamaOutputSchema();

        try {
            IdentitasEntity entity=identitasRepository.findByNama(request.getNama());
            outputSchema.setNama(request.getNama());
            outputSchema.setUmur(entity.getUmur());

            response.setOutputSchema(outputSchema);

            responseHelper.setResponseMessage("S001", null, response);
        } catch (Exception e) {
            e.printStackTrace();
            responseHelper.setResponseMessage("E002", null, response);
        }

        return response;
    }
}
