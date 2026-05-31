package com.company.util;

import java.math.BigDecimal;
import java.util.*;

public class Constant {
	public static String DATABASE_DS = "mortgageDigitalDS"; 
	public static String EMPTY_STRING = ""; 
	public static String CONVERT_TO_BLANK_STRING = "|BLANK|"; 
	public static String PCSM_RESULT_BPM ="PCSM_RESULT_BPM";
	public static String PCSM_RESULT_Y ="CONTINUE";
	public static String CCY_IDR = "IDR";

	// property category
	public static String PROPERTY_CATEGORY_PRIMARY = "01";

	// property detail
    public static Map<String, String> DEED_TYPE = new HashMap<String, String>() {{
        put("AJB", "1");
        put("PPJB", "2");
    }};

	// applicant type
	public static String BORROWER = "MA";
	public static String CO_BORROWER = "JA";
	public static String MORTGAGOR = "MO";
	public static String COMPANY = "CP";
	public static String PROPERTY_OWNER = "OP";
	public static String EMERGENCY_CONTACT = "EC";
	public static String COMPANY_BORROWER = "MA_CP";
	public static String COMPANY_CO_BORROWER = "JA_CP";
	public static List<String> APPLICANT_TYPE = Arrays.asList("MA","JA");

    // applicant checking type
	public static String AML_CHECK = "AML";
	public static String KYC_CHECK = "KYC";
	public static String INCOME_CHECK = "INCOME";
	public static String WEALTH_CHECK = "WEALTH";
	public static String CREDIT_CHECK = "CREDIT";
	public static String FRAUD_CHECK = "FRAUD";
	public static String FRAUD_ECON_CHECK = "FRAUD_ECON";
	
	public static String REQUEST_AML_CHECK = "SS005";
	public static String REQUEST_WEALTH_CHECK = "SS007";
	public static String REQUEST_CREDIT_CHECK = "SS006";

	public static String RESPONSE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSS";


    // credit checking
    public static String CREDIT_CHECK_EXTERNAL = "EXTERNAL";
    public static String CREDIT_CHECK_EXTERNAL_PEFINDO = "PEFINDO";
    public static String CREDIT_CHECK_INTERNAL = "INTERNAL";
    public static String CREDIT_CHECK_INTERNAL_PIPELINE = "PIPELINE";
    public static String CREDIT_CHECK_INTERNAL_SELF_PIPELINE = "SELF_PIPELINE";
    public static String CREDIT_CHECK_MANUAL = "MANUAL";
    // internal
    public static String CREDIT_MTG_VEHICLE = "064";
    public static String ERR_CD_NOT_FOUND = "14";
    public static String ERR_CD_SUCCESS = "00";
    public static String LOAN_ACCT_DETAIL_MORTGAGE = "MTG";
    public static String LOAN_ACCT_DETAIL_PERSONAL_LOAN = "PL";
    public static String LOAN_ACCT_DETAIL_REVOLVING_LOAN = "RL";
    public static String LOAN_ACCT_DETAIL_OVERDRAFT = "OL";
    public static String LOAN_ACCT_DETAIL_KONVEN = "ILN";
    public static String LOAN_ACCT_DETAIL_SYARIAH = "T24";
    public static String APP_STATUS_REJECTED = "05";
    public static Set<String> FAC_STATUS_NOT_INCLUDE = new HashSet<String>() {{
        add("Matured");
        add("Inactive");
    }};
    public static Set<String> LOAN_ACCT_DETAIL_STATUS_ACTIVE_SET = new HashSet<String>() {{
        add("New Loan");
        add("Active");
    }};

    // pefindo
    public static String PEFINDO_INSURED = "INSURED";
    public static Map<String, String> MAP_SUBJECT_INFO = new HashMap<String, String>() {{
        put("AddressList", "Address");
        put("ContactList", "Contact");
        put("GeneralList", "General");
        put("IdentificationsList", "Identifications");
    }};
    public static Map<String, String> PEFINDO_PRODUCT_CD = new HashMap<String, String>() {{
        put("Staff Loan", "MTG");
        put("HOUSING LOAN", "MTG");
        put("Mortgage", "MTG");
        put("CREDIT CARD", "CC");
        put("Credit Card", "CC");
        put("PERSONAL LOAN", "PL");
        put("Personal Loan", "PL");
        put("REVOLVING LOAN", "RL");
        put("Revolving Loan", "RL");

        put("OVER DRAFT", "OD");
        put("AUTO LOAN", "AL");
        put("LC", "LC");
        put("BG", "GNT");
        put("TERM LOAN", "TL");
        put("Term Financing", "TRF");
    }};
    public static String PEFINDO_PRODUCT_CD_SECURITIES = "SEC";
    public static String PEFINDO_PRODUCT_NAME_SECURITIES = "SECURITIES";
    public static String PEFINDO_PRODUCT_CD_OTHER_LIABILITIES = "OL";
    public static String PEFINDO_PRODUCT_NAME_OTHER_LIABILITIES = "OTHER LIABILITIES";


    public static String PEFINDO_CONTRACT_OPEN = "Open";
    public static String PEFINDO_CONTRACT_CLOSED = "Closed";
    public static String NO = "N";
	public static String YES = "Y";
	public static String YES_DESC = "YES";
	public static String SYSTEM = "SYSTEM";
	public static String ID_ADDRESS = "01";
	public static String DOMICILE_ADDRESS = "02";
	public static String MAILING_ADDRESS = "05";
	public static String WORK_ADDRESS = "06";
	public static String KTP = "KT";
	public static String HANDPHONE = "HP1";
	public static String OFFICEPHONE1 = "OFFICEPHONE1";
	public static String HOMEPHONE1 = "HOMEPHONE1";
	public static String GROSS_INCOME = "001";
	public static String BONUS = "005";
	public static String FLAG_PREVIOUS_BONUS_Y = "Y";
	public static String FLAG_PREVIOUS_BONUS_N = "N";
	public static String MARITAL_STATUS_CD_MARRIED = "M";
	public static String EMPLOYMENT_TYPE_SELF_EMPLOYED = "F";

	// untuk inq saat process amlock (samakan dengan nama field di response inq amlock)
	public static String AML_PROCESS_APPLICANT_NAME = "ApplicantName";
	public static String AML_PROCESS_SPOUSE_NAME = "SpouseName";
	public static String AML_PROCESS_APPLICANT_COMPANY_NAME = "CompanyNameApplicant";
	public static String AML_PROCESS_SPOUSE_COMPANY_NAME = "CompanySpouseApplicant";

    public static String AML_DHN_LIST = "DHNList";
    public static String AML_INTERNAL_LIST = "ListInternal";
    public static String AML_WORLD_CHECK_SANCTION_LIST = "WorldcheckSanction";
    public static String AML_RESULT_CLEAN = "01";
    public static String AML_RESULT_AUTO_REJECT = "02";
    public static String AML_RESULT_ESCALATION = "03";

    public static String SAVE_AML_TYPE_RESULT = "RESULT";
    public static String SAVE_AML_TYPE_SUSPECT = "SUSPECT";

	public static int APP_NUMBER_LENGTH = 14; // 15 digit, karna mulai dari 0, maka substring nya 14
	public static String CALL3RD_PARTY_BORROWER = "01";
	public static String CALL3RD_PARTY_CO_BORROWER = "02";
	public static String DATE_FORMAT = "yyyy-MM-dd";
	public static String NIB_STATUS_TERDAFTAR = "terdaftar";
	public static String NIB_STATUS_TERDAFTAR_PCSM = "TERDAFTAR";

	// untuk process kyc result
	public static String KYC_SOURCE_THIRD_PARTY = "Third Party API";
	public static String KYC_SOURCE_DUKCAPIL = "Dukcapil API";
	public static String KYC_PASS = "Pass";
	public static String KYC_FAIL = "Fail";
    public static String KYC_SESUAI = "SESUAI";

	public static String KYC_FIELD_NIK = "nik";
	public static String KYC_FIELD_NAME = "NamaLengkap";
	public static String KYC_FIELD_GENDER = "JenisKelamin";
	public static String KYC_FIELD_POB = "TempatLahir";
	public static String KYC_FIELD_DOB = "TanggalLahir";
	public static String KYC_FIELD_MARITAL_STATUS = "StatusKawin";

    public static String KYC_INPUT_SPOOFING = "Photo Spoofing";
    public static String KYC_INPUT_FACEBIO = "Face Biometric";
    public static String KYC_INPUT_NIK = "KTP No.";
    public static String KYC_INPUT_NAME = "Applicant Name";
    public static String KYC_INPUT_GENDER = "Gender";
    public static String KYC_INPUT_POB = "Place of Birth";
    public static String KYC_INPUT_DOB = "Date of Birth";
    public static String KYC_INPUT_MARITAL_STATUS = "Marital Status";

    // untuk process wealth result
    public static String PERMATA_BANK = "PermataBank";
    public static String WEALTH_CHECK_INTERNAL = "INTERNAL";
    public static String WEALTH_CHECK_MANUAL = "MANUAL";
    public static String WEALTH_CHECK_MANUAL_PERVIOS = "PERFIOS";
    public static String WEALTH_CURRENT_ACCOUNT = "CA";
    public static String WEALTH_SAVING_ACCOUNT = "SA";
    public static String WEALTH_TIME_DEPOSIT = "TD";
    public static String WEALTH_MUTUAL_FUND = "MF";
    public static String WEALTH_BONDS = "BONDS";
    public static Set<String> WEALTH_COUNTED_CCY = new HashSet<String>() {{
       add("IDR");
       add("SGD");
       add("USD");
       add("EUR");
       add("GBP");
       add("HKD");
       add("AUD");
    }};

    // instinct
    public static String INSTINCT_SUSPICIOUS = "S";




	
	public static String PCSM_GROUP_IN_OUT = "IN_OUT";
	public static HashMap<String, String> PCSM_RESULT = new HashMap<String, String>() {{
        put("DECLINE", "N");
        put("REFER TO BPM", "NB");
        put("REFER TO BRANCH", "NBR");
        put("REFER TO CU", "NC");
        put("CONTINUE", "Y");
        put("ACCEPT", "YA");

    }};

	// document
    public static final String CONTENT_TYPE_XLS = "application/vnd.ms-excel";
    public static final String CONTENT_TYPE_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    public static final String CONTENT_TYPE_PDF = "application/pdf";

    // cert type
    public static final String CERT_TYPE_CD_BORROWER = "00009";
    public static final String CERT_TYPE_CD_CO_BORROWER = "00010";


    public static final String DOC_BORROWER = "APPLICANT";
    public static final String DOC_CO_BORROWER = "APPLICANT_SPOUSE";
    public static final String DOC_STATUS_CD_TO_BE_OBTAINED = "01";
    public static final String DOC_STATUS_CD_RECEIVED = "02";
    public static final String DOC_STATUS_CD_UNDER_REVIEW = "05";

    public static final String PCSM_APPEAL = "PCSMAppeal";

    // submission appeal
    public static final String APPEAL_PLAFOND = "R001";
    public static final String APPEAL_INSTALLMENT = "R002";
    public static final String APPEAL_PROPERTY = "R003";

    // mtg_segment_cd rank
    public static final String REGULER_SEGMENT_CD = "RG";
    public static final String PAYROLL_SEGMENT_CD = "PAY";
    public static final String PREFERRED_SEGMENT_CD = "PF";
    public static final String PRIORITY_SEGMENT_CD = "PR";
    public static HashMap<String, Integer> MTG_SEGMENT_CD_RANK = new HashMap<String, Integer>() {{
        put("PR", 1);
        put("PF", 2);
        put("RG", 3);
        put("PAY", 4);
    }};
    public static HashMap<Integer, String> MTG_SEGMENT_RANK_CD = new HashMap<Integer, String>() {{
        put(1, "PR");
        put(2, "PF");
        put(3, "RG");
        put(4, "PAY");
    }};

    // ver
    public static final String VER_TYPE_BUSINESS_VISIT = "1001";
    public static final String VER_TYPE_HOME_VISIT = "1002";
    public static final String VER_TYPE_INTERNAL_VISIT = "1003";
    public static final String VER_METH_VISIT = "Visit";
    public static final String BUSINESS_VISIT = "BV";
    public static final String HOME_VISIT = "RV";
    public static final List<String> VENDOR_VER_EKSTERNAL = Arrays.asList("fsWahana","fsValdo");

    // ver status
    public static HashMap<String, String> VER_STATUS_CD = new HashMap<String, String>() {{
        put("inProgress","1");
        put("completed","2");
        put("draft","3");
        put("notYetStarted","4");
    }};

    // ver result
    public static HashMap<String, String> VER_RESULT_CD = new HashMap<String, String>() {{
        put("positive","1");
        put("negative","2");
    }};

    // insurance
    public static final String INSURANCE_TYPE_FIRE = "F";
    public static final String INSURANCE_TYPE_LIFE = "L";
    public static final String PREMIUM_TYPE_STANDARD = "01";
    public static final String PREMIUM_TYPE_EXTRA = "02";
    public static final String INSURANCE_STATUS_ACTIVE = "2";
    public static final String INSURANCE_STATUS_INACTIVE = "1";

    // fee
    public static final String SUBSIDY_METHOD_BASELINE = "1";
    public static final String SUBSIDY_METHOD_ADD_BASELINE = "2";
    public static final String SUBSIDY_METHOD_OVERRIDE = "3";
    public static final String CERT_TYPE_PPJB = "2";
    public static final String CERT_TYPE_AJB = "1";
    public static final String FEE_CATEGORY_INSURANCE = "IN002";
    public static final String FEE_CATEGORY_NOTARY = "NO003";
    public static final String FEE_CATEGORY_COVENANT_HOLD_AMT = "CO001";
    public static final BigDecimal DEFAULT_VALUE_NULL = new BigDecimal("0");
    public static final String RELATED_TO_CUW = "RT0005";
    public static final String CATEGORY_CD = "CO001";
    public static final String CALCULATE_WITH_SUM_INS = "01";
    public static final String CALCULATE_WO_SUM_INS = "02";

    // mpc
    public static final String PROGRAM_TYPE_DEVELOPER = "01";
    public static final String PROGRAM_TYPE_SEGMENT = "02";
    public static final String ELIG_GROUP_CD_SUB_PRODUCT = "1";
    public static final String SUBSIDY_CATEGORY_INT_RATE = "01";
    public static final String SUBSIDY_CATEGORY_FEE = "02";
    public static final String SUBSIDY_CATEGORY_PREMIUM = "03";
    public static final String SUBSIDY_CATEGORY_FEE_PREMIUM = "04";
    public static final String MPC_ALL_VALUE_ELIGIBLE = "XX000";
    public static final String LOAN_PURPOSE_PUR = "10";

    // PLUS
    public static final String PLUS_DATA_TYPE_NUMBER = "N";
    public static final String PLUS_DATA_TYPE_STRING = "S";

    // RequestType
    public static final String REQ_TYPE_INTERNAL_SURVEY = "SS004";
    public static final String REQ_TYPE_BV = "SS002";
    public static final String REQ_TYPE_RV = "SS003";

    public static final String SHARIAH_SUB_PRODUCT_CD = "S";
    public static final String CONVENT_SUB_PRODUCT_CD = "C";


    // error code
    public static final String ESB_ERR_CD_SUCCESS = "00";
    public static final String ESB_ERR_CD_NOT_FOUND = "14";
    public static final String ERR_CD_ERROR = "error code not success";
    public static final String ERR_CD_STATUS_NULL = "null error code";
    public static final String ERR_CD_FAILED_PARSE = "parsing error";
}