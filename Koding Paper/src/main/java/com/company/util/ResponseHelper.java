package com.company.util;

import com.company.model.restGenericResponse.RestErrorSchema;
import com.company.model.restGenericResponse.RestGenericResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;


@Component
public class ResponseHelper {
	@Value("#{${message-code-wsdl}}")
	Map<String, String> messageCodeWsdl;

	@Autowired
    ObjectMapper objectMapper;

	public void setResponseMessage (String messageCode, String errorMessage, Object responseObject) {
		try {
			String[] responseCodeMsg = messageCodeWsdl.get(messageCode).split("\\|");

			Map<String, String> errorSchema = new HashMap<>();
			errorSchema.put("errorCode", responseCodeMsg[0]);
			if (errorMessage!=null) errorSchema.put("errorMessage", errorMessage);
			else errorSchema.put("errorMessage", responseCodeMsg[1]);

			Map<String, Object> responseSchema = new HashMap<>();
			responseSchema.put("errorSchema", errorSchema);

			objectMapper.updateValue(responseObject, responseSchema);
		} catch (Exception ignored) {
		}
	}


	public ResponseEntity setRestResponseMessage (HttpStatus httpStatus, String messageCode, String errorMessage, Object responseData) {
		try {
			String[] responseCodeMsg = messageCodeWsdl.get(messageCode).split("\\|");
			RestErrorSchema restErrorSchema = new RestErrorSchema();
			restErrorSchema.setErrorCode(responseCodeMsg[0]);
			if (errorMessage!=null) restErrorSchema.setErrorMessage(errorMessage);
			else restErrorSchema.setErrorMessage(responseCodeMsg[1]);

			RestGenericResponse restGenericResponse = new RestGenericResponse();
			restGenericResponse.setErrorSchema(restErrorSchema);
			restGenericResponse.setResponseData(responseData);

			return ResponseEntity.status(httpStatus).body(restGenericResponse);
		} catch (Exception ignored) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("internal server error");
		}
	}
}
