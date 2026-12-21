package com.company.service;

import com.company.soapStubs.dto.ReportRequest;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.*;

@Service
public class ReportService {

    public byte[] generate(ReportRequest request) throws Exception {

        JasperReport jasperReport =
                JasperBuilder.build(request.getHeaders());

        Collection<Map<String, ?>> datasource = new ArrayList<>();

        for (List<Object> row : request.getRows()) {

            Map<String, Object> map = new HashMap<>();

            for (int i = 0; i < row.size(); i++) {
                map.put("COL_" + i, row.get(i));
            }

            datasource.add(map);
        }

        JRMapCollectionDataSource ds =
                new JRMapCollectionDataSource(datasource);

        Map<String,Object> parameter = new HashMap<>();

        parameter.put("REPORT_TITLE",request.getTitle());

        JasperPrint print =
                JasperFillManager.fillReport(
                        jasperReport,
                        parameter,
                        ds
                );

        ByteArrayOutputStream baos =
                new ByteArrayOutputStream();

        JasperExportManager.exportReportToPdfStream(
                print,
                baos
        );

        return baos.toByteArray();

    }

}