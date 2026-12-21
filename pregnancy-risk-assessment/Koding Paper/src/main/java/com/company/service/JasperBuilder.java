package com.company.service;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import net.sf.jasperreports.engine.type.ModeEnum;
import net.sf.jasperreports.engine.type.ScaleImageEnum;
import net.sf.jasperreports.engine.type.VerticalTextAlignEnum;

import java.awt.*;
import java.util.List;

public class JasperBuilder {

    private static final int PAGE_WIDTH = 842;
    private static final int PAGE_HEIGHT = 595;

    private static final int LEFT_MARGIN = 20;
    private static final int RIGHT_MARGIN = 20;
    private static final int TOP_MARGIN = 20;
    private static final int BOTTOM_MARGIN = 20;


    public static JasperReport build(List<String> headers) throws JRException {


        JasperDesign design = new JasperDesign();

        design.setName("DynamicReport");

        design.setPageWidth(PAGE_WIDTH);
        design.setPageHeight(PAGE_HEIGHT);

        design.setLeftMargin(LEFT_MARGIN);
        design.setRightMargin(RIGHT_MARGIN);
        design.setTopMargin(TOP_MARGIN);
        design.setBottomMargin(BOTTOM_MARGIN);

        design.setColumnWidth(
                PAGE_WIDTH - LEFT_MARGIN - RIGHT_MARGIN
        );


        // ===========================
        // STYLE
        // ===========================

        JRDesignStyle style = new JRDesignStyle();

        style.setName("Default");
        style.setDefault(true);

        style.setFontName("SansSerif");
        style.setFontSize(10f);

        design.addStyle(style);



        // ===========================
        // PARAMETER
        // ===========================

        JRDesignParameter parameter = new JRDesignParameter();

        parameter.setName("REPORT_TITLE");
        parameter.setValueClass(String.class);

        design.addParameter(parameter);



        // ===========================
        // TITLE
        // ===========================

        JRDesignBand titleBand = new JRDesignBand();

        titleBand.setHeight(80);

        JRDesignImage logo = new JRDesignImage(design);

        logo.setX(0);
        logo.setY(5);

        logo.setWidth(60);
        logo.setHeight(60);

        logo.setScaleImage(
                ScaleImageEnum.RETAIN_SHAPE
        );


        JRDesignExpression logoExp =
                new JRDesignExpression();

        logoExp.setText(
                "\"C:/Users/vanes/Downloads/logo.png\""
        );

        logoExp.setValueClass(
                String.class
        );

        logo.setExpression(logoExp);


        titleBand.addElement(logo);



        JRDesignTextField title = new JRDesignTextField();

        title.setX(0);
        title.setY(5);

        title.setWidth(design.getColumnWidth());
        title.setHeight(30);


        title.setHorizontalTextAlign(
                HorizontalTextAlignEnum.CENTER
        );

        title.setVerticalTextAlign(
                VerticalTextAlignEnum.MIDDLE
        );


        title.setFontSize(18f);
        title.setBold(true);


        JRDesignExpression titleExp =
                new JRDesignExpression();

        titleExp.setText("$P{REPORT_TITLE}");
        titleExp.setValueClass(String.class);


        title.setExpression(titleExp);


        titleBand.addElement(title);



        design.setTitle(titleBand);




        // ===========================
        // HEADER
        // ===========================


        JRDesignBand headerBand =
                new JRDesignBand();

        headerBand.setHeight(30);



        // ===========================
        // DETAIL
        // ===========================

        JRDesignBand detailBand =
                new JRDesignBand();

        detailBand.setHeight(25);



        int totalColumn = headers.size();

        int columnWidth =
                design.getColumnWidth() / totalColumn;



        for(int i = 0; i < headers.size(); i++){


            // ===========================
            // FIELD
            // ===========================


            JRDesignField field =
                    new JRDesignField();

            field.setName("COL_" + i);

            // jangan Object
            field.setValueClass(String.class);


            design.addField(field);



            // ===========================
            // HEADER CELL
            // ===========================


            JRDesignStaticText header =
                    new JRDesignStaticText();


            header.setX(i * columnWidth);

            header.setY(0);

            header.setWidth(columnWidth);

            header.setHeight(30);



            header.setText(headers.get(i));


            header.setBold(true);

            header.setFontSize(10f);



            header.setHorizontalTextAlign(
                    HorizontalTextAlignEnum.CENTER
            );

            header.setVerticalTextAlign(
                    VerticalTextAlignEnum.MIDDLE
            );


            header.setMode(
                    ModeEnum.OPAQUE
            );

            header.setBackcolor(
                    new Color(220,220,220)
            );



            header.getLineBox()
                    .getPen()
                    .setLineWidth(0.5f);


            header.getLineBox()
                    .setPadding(5);



            headerBand.addElement(header);




            // ===========================
            // VALUE CELL
            // ===========================


            JRDesignTextField value =
                    new JRDesignTextField();



            value.setX(i * columnWidth);

            value.setY(0);

            value.setWidth(columnWidth);

            value.setHeight(25);



            value.setHorizontalTextAlign(
                    HorizontalTextAlignEnum.CENTER
            );


            value.setVerticalTextAlign(
                    VerticalTextAlignEnum.MIDDLE
            );


            value.setBlankWhenNull(true);



            // penting
            value.setStretchWithOverflow(true);


            JRDesignExpression exp =
                    new JRDesignExpression();


            exp.setText(
                    "$F{COL_" + i + "}"
            );


            exp.setValueClass(
                    String.class
            );


            value.setExpression(exp);




            // BORDER DETAIL

            value.getLineBox()
                    .getPen()
                    .setLineWidth(0.5f);


            value.getLineBox()
                    .setPadding(5);



            detailBand.addElement(value);


        }



        design.setColumnHeader(headerBand);


        ((JRDesignSection)
                design.getDetailSection())
                .addBand(detailBand);



        return JasperCompileManager
                .compileReport(design);

    }

}