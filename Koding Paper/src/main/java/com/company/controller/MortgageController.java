//package main.java.com.company.controller;
//
//import com.alpabit.pcsm.service.PcsmServiceForBPM;
//import com.fasterxml.jackson.databind.JsonNode;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.MediaType;
//import org.springframework.web.bind.annotation.CrossOrigin;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RestController;
//
//
//@RestController
//@CrossOrigin
//public class MortgageController {
//    @Autowired
//    PcsmServiceForBPM pcsmServiceForBPM;
//
//
//    @PostMapping(value = "/pcsmService", produces = MediaType.APPLICATION_JSON_VALUE)
//    public Object processPCSM(@RequestBody JsonNode body) {
//        return pcsmServiceForBPM.processPCSM(body);
//    }
//
//}
