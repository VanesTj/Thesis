package com.company.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;

public class LoggingUtil {
    public static boolean isProduction = false;
    public static ObjectMapper objectMapper = new ObjectMapper();
    private static final String titleFormat = "\n=== %s ===";

    public static void infoLog(Logger log, String format, Object... listObject) {
        // development
        if (!isProduction) {
            log.info(format, listObject);
        }
    }

    public static void infoReqLog(Logger log, String title, Object request) throws Exception {
        // development
        if (!isProduction) {
            log.info(String.format(titleFormat, title));
            log.info(log.getName());
            log.info("request: {}", objectMapper.writeValueAsString(request));
        }
    }

    public static void infoResLog(Logger log, String title, Object response) throws Exception {
        // development
        if (!isProduction) {
            log.info(title + " response: {}", objectMapper.writeValueAsString(response));
        }
    }

    // error
    public static void errorLog(Logger log, String title, Object request, Exception e) {
        try {
            // development
            if (!isProduction) {
                errorLog(log, e);
            }
            // production
            else {
                log.error(String.format(titleFormat, title));
                log.error(log.getName());
                log.error("request: {}", objectMapper.writeValueAsString(request));
                errorLog(log, e);
            }
        } catch (Exception ignored) {}
    }

    public static void errorLog(Logger log, Exception e) {
        log.error("\n=== Error Log ===");
        log.error("Cause: {}", e.toString());
        for (StackTraceElement stack : e.getStackTrace()) {
            log.error("Stack: {}", stack);
        }
        Throwable rootCause = e.getCause();
        while (rootCause!=null) {
            log.error("RootCause: {}", rootCause.toString());
            for (StackTraceElement stack : rootCause.getStackTrace()) {
                log.error("Stack: {}", stack);
            }
            rootCause = rootCause.getCause();
        }
    }
}
