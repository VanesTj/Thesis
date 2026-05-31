package com.company.config;

import com.company.util.LoggingUtil;
//import com.service.database.util.CacheQueryStatement;
//import com.alpabit.service.databaseService.AlpaDataLayer;
//import com.alpabit.service.databaseService.impl.AlpaDataLayerImpl;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.TimeZone;

@Component
public class CommonBean {
	@Bean
	public ObjectMapper objectMapper() {
		ObjectMapper objectMapper = new ObjectMapper();
		// setting untuk ignore field yang tidak ada di object tujuan
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
		// setting agar object mapper tidak mengambil nilai null
		objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
		// setting pakai local timezone
		objectMapper.setTimeZone(TimeZone.getTimeZone("Asia/Jakarta"));
		// oracle.TIMESTAMP failed to serialize
		objectMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

		LoggingUtil.objectMapper = objectMapper;

		return objectMapper;
	}

	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}


	@Value("${isProduction}")
	private boolean isProduction;
	@Bean
	public void loggingConfig() {
		LoggingUtil.isProduction = isProduction;
	}

	// config alpaDataLayer
//	@Value("${queryRootDir}")
//	private String queryRootDir;
//	@Bean
//	public AlpaDataLayer alpaDataLayer() {
//		AlpaDataLayer alpaDataLayer = new AlpaDataLayerImpl();
//		System.out.println("queryRootDir: " + queryRootDir);
//		CacheQueryStatement.getInstance().setRootDir(queryRootDir);
//		return alpaDataLayer;
//	}
}
