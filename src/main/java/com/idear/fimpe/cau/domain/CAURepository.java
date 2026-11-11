package com.idear.fimpe.cau.domain;

import com.idear.fimpe.enums.OperationType;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface CAURepository {

    LocalDateTime getOldestTransactionDateNonExported(OperationType operationType);

    List<CAUNumberControl> getCAUList();

    List<CAUTransaction> getRechargeTransactions(CAUNumberControl CAUNumberControl, LocalDateTime startDate, LocalDateTime endDate);

    void updateTransactionsSent(CAUNumberControl CAUNumberControl) throws SQLException;

    void updateSuccessfulAckReceived(Long folioCut, LocalDateTime receivedDate, String fileName) throws SQLException;

    void updateErrorAckReceived(Long folioCut, LocalDateTime receivedDate) throws SQLException;

    List<CAUReportRecord> getCAUReportRecords(LocalDateTime startDate, LocalDateTime endDate);

    void collectCAUReportRecordInfo(List<CAUReportRecord> CAUReportRecordList, LocalDateTime startDate, LocalDateTime endDate);

    List<Long> getPackagesWithNoAnswer(int daysToConsiderNoAnswer);

    void updatePackagesWithNoAnswerAsNews(List<Long> packagesIds);
}
