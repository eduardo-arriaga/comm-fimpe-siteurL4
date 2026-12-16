package com.idear.fimpe.properties;

import com.idear.fimpe.helpers.encryption.RC4;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class PropertiesHelper {
    public static String VERSION = "1.14";
    public static String PROJECT_NAME = "L4";
    public static String DB_HOST;
    public static String DB_NAME;
    public static String DB_USER;
    public static String DB_PASSWORD;

    public static String MAX_LOG_FILES;
    public static String MAX_SIZE_FILE_LOG;
    public static String TECHNOLOGIC_PROVIDER_ID;
    public static String KEY_PRIVATE;
    public static String KEY_PUBLIC_FILE_NAME;
    public static int DOWNLOAD_ATTEMPTS;
    public static int MAX_TRANSACTIONS_PER_FILE = 1000;
    public static int WAIT_TIME_TO_DOWNLOAD;
    public static int DAYS_TO_CONSIDER_NO_ANSWER = 5;
    public static boolean MAKE_SEND_BASED_ON_PERIOD_OF_DATES;
    public static LocalDateTime START_SEND_DATE;
    public static LocalDateTime END_SEND_DATE;
    public static String FIMPE_DOMAIN;
    public static String MAIL_USER;
    public static String MAIL_PASSWORD;
    public static String MAIL_ADDRESSES_PATH;
    public static String MAIL_SERVER_DOMAIN;
    public static String MAIL_PORT;

    public static void loadProperties(String configPathFile) throws IOException {
        Properties properties = new Properties();
        //Abrir el recurso y cerrarlo despues de usado
        try (FileInputStream fileInputStream = new FileInputStream(configPathFile)) {
            properties.load(fileInputStream);
        }
        //Desencriptar las propiedades
        RC4 decrypter = new RC4();
        DB_HOST = decrypter.decryptString(properties.getProperty(PropertiesApp.DB_HOST.name()).trim());
        DB_NAME = decrypter.decryptString(properties.getProperty(PropertiesApp.DB_NAME.name()).trim());
        DB_USER = decrypter.decryptString(properties.getProperty(PropertiesApp.DB_USER.name()).trim());
        DB_PASSWORD = decrypter.decryptString(properties.getProperty(PropertiesApp.DB_PASSWORD.name()).trim());

        KEY_PRIVATE = decrypter.decryptString(properties.getProperty(PropertiesApp.KEY_PRIVATE.name()).trim());
        KEY_PUBLIC_FILE_NAME = decrypter.decryptString(properties.getProperty(PropertiesApp.KEY_PUBLIC_FILE_NAME.name()).trim());

        MAX_LOG_FILES = properties.getProperty(PropertiesApp.MAX_LOG_FILES.name(), "10").trim();
        MAX_SIZE_FILE_LOG = properties.getProperty(PropertiesApp.MAX_SIZE_FILE_LOG.name(), "10MB").trim();
        TECHNOLOGIC_PROVIDER_ID = properties.getProperty(PropertiesApp.TECHNOLOGIC_PROVIDER_ID.name()).trim();
        DOWNLOAD_ATTEMPTS = Integer.parseInt(properties.getProperty(PropertiesApp.DOWNLOAD_ATTEMPTS.name(), "10").trim());
        WAIT_TIME_TO_DOWNLOAD = Integer.parseInt(properties.getProperty(PropertiesApp.WAIT_TIME_TO_DOWNLOAD.name(), "2"));
        DAYS_TO_CONSIDER_NO_ANSWER = Integer.parseInt(properties.getProperty(PropertiesApp.DAYS_TO_CONSIDER_NO_ANSWER.name(), "7").trim());

        MAKE_SEND_BASED_ON_PERIOD_OF_DATES = Boolean.parseBoolean(properties.getProperty(PropertiesApp.MAKE_SEND_BASED_ON_PERIOD_OF_DATES.name(), "false").trim());

        if (MAKE_SEND_BASED_ON_PERIOD_OF_DATES) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
            try {
                START_SEND_DATE = LocalDateTime.parse(properties.getProperty(PropertiesApp.START_SEND_DATE.name(), "").trim(), formatter);
                END_SEND_DATE = LocalDateTime.parse(properties.getProperty(PropertiesApp.END_SEND_DATE.name(), "").trim(), formatter);
            } catch (Exception e) {
                LocalDateTime now = LocalDateTime.now();
                START_SEND_DATE = LocalDateTime.of(now.getYear(), now.getMonthValue(), 1, 0, 0, 0);
                END_SEND_DATE = LocalDateTime.of(now.getYear(), now.getMonthValue(), now.getMonth().maxLength(), 23, 59, 59);
            }
        }
        FIMPE_DOMAIN = properties.getProperty(PropertiesApp.FIMPE_DOMAIN.name(), "camprod.fimpe.org").trim();
        MAIL_USER = properties.getProperty(PropertiesApp.MAIL_USER.name(), "fimpetweet@bea.com.mx").trim();
        MAIL_PASSWORD = decrypter.decryptString(properties.getProperty(PropertiesApp.MAIL_PASSWORD.name(), "fimpetweet@bea.com.mx").trim());
        MAIL_ADDRESSES_PATH = properties.getProperty(PropertiesApp.MAIL_ADDRESSES_PATH.name(), "addresses.txt").trim();
        MAIL_SERVER_DOMAIN = properties.getProperty(PropertiesApp.MAIL_SERVER_DOMAIN.name(), "mail.bea.com.mx").trim();
        MAIL_PORT = properties.getProperty(PropertiesApp.MAIL_PORT.name(), "26").trim();
    }

    //Nombre de las propiedades en el archivo
    enum PropertiesApp {
        DB_HOST,
        DB_NAME,
        DB_USER,
        DB_PASSWORD,
        KEY_PRIVATE,
        KEY_PUBLIC_FILE_NAME,
        MAX_LOG_FILES,
        MAX_SIZE_FILE_LOG,
        TECHNOLOGIC_PROVIDER_ID,
        DOWNLOAD_ATTEMPTS,
        WAIT_TIME_TO_DOWNLOAD,
        DAYS_TO_CONSIDER_NO_ANSWER,
        MAKE_SEND_BASED_ON_PERIOD_OF_DATES,
        START_SEND_DATE,
        END_SEND_DATE,
        FIMPE_DOMAIN,
        MAIL_USER,
        MAIL_PASSWORD,
        MAIL_ADDRESSES_PATH,
        MAIL_SERVER_DOMAIN,
        MAIL_PORT
    }
}
