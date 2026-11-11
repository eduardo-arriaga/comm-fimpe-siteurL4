package com.idear.fimpe.cau.application;

import com.idear.fimpe.cau.domain.CAUReportRecord;
import com.idear.fimpe.cau.domain.CAURepository;
import com.idear.fimpe.cau.infraestructure.CAUReportExcel;
import com.idear.fimpe.helpers.dates.DateHelper;
import org.apache.poi.ss.usermodel.Workbook;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CAUReportService {
    private CAURepository CAURepository;
    private Workbook workbook;
    private List<CAUReportRecord> CAUReportRecordList;
    private CAUReportExcel CAUReportExcel;

    public CAUReportService(CAURepository CAURepository, Workbook workbook) {
        this.CAURepository = CAURepository;
        this.workbook = workbook;
        CAUReportRecordList = new ArrayList<>();
    }

    public void createReport() {
        LocalDateTime startLocalDate =
                DateHelper.getLocalDateFromHourMinuteSecond(LocalDateTime.now(), 0, 0, 0);
        LocalDateTime endLocalDate =
                DateHelper.getLocalDateFromHourMinuteSecond(LocalDateTime.now(), 23, 59, 59);

        CAUReportRecordList = CAURepository.getCAUReportRecords(startLocalDate, endLocalDate);
        CAURepository.collectCAUReportRecordInfo(CAUReportRecordList, startLocalDate, endLocalDate);

        CAUReportExcel = new CAUReportExcel(CAUReportRecordList, workbook);
        CAUReportExcel.createTable();
    }

    public int getRecordsOk() {
        int result = 0;
        for (CAUReportRecord CAUReportRecord : CAUReportRecordList) {
            result += CAUReportRecord.getRechargeRecordsOk();
        }
        return result;
    }

    public int getRecordsError() {
        int result = 0;
        for (CAUReportRecord CAUReportRecord : CAUReportRecordList) {
            result += CAUReportRecord.getRechargeRecordsError();
        }
        return result;
    }


    public String getReportName() {
        return CAUReportExcel.REPORT_NAME;
    }
}
