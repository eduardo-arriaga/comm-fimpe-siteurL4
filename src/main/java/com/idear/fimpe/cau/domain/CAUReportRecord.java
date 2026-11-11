package com.idear.fimpe.cau.domain;

import java.util.ArrayList;
import java.util.List;

public class CAUReportRecord {

    private Long establishmentId;
    private String establishmentDescription;
    private Integer rechargeRecordsOk;
    private Integer rechargeRecordsError;

    public CAUReportRecord(Long establishmentId, String establishmentDescription) {
        this.establishmentId = establishmentId;
        this.establishmentDescription = establishmentDescription;
        rechargeRecordsOk = 0;
        rechargeRecordsError = 0;
    }

    public Long getEstablishmentId() {
        return establishmentId;
    }

    public void setEstablishmentId(Long establishmentId) {
        this.establishmentId = establishmentId;
    }

    public String getEstablishmentDescription() {
        return establishmentDescription;
    }

    public void setEstablishmentDescription(String establishmentDescription) {
        this.establishmentDescription = establishmentDescription;
    }

    public Integer getRechargeRecordsOk() {
        return rechargeRecordsOk;
    }

    public void setRechargeRecordsOk(Integer rechargeRecordsOk) {
        this.rechargeRecordsOk = rechargeRecordsOk;
    }

    public Integer getRechargeRecordsError() {
        return rechargeRecordsError;
    }

    public void setRechargeRecordsError(Integer rechargeRecordsError) {
        this.rechargeRecordsError = rechargeRecordsError;
    }

    public static List<String> getHeaders(){
        List<String> headers = new ArrayList<>();
        headers.add("Id CAU");
        headers.add("Estacion");
        headers.add("Recarga Exitoso");
        headers.add("Recarga Error");
        return headers;
    }

    public List<String> getOrderValues(){
        List<String> classOrderValues = new ArrayList<>();
        classOrderValues.add(String.valueOf(establishmentId));
        classOrderValues.add(establishmentDescription);
        classOrderValues.add(String.valueOf(rechargeRecordsOk));
        classOrderValues.add(String.valueOf(rechargeRecordsError));
        return classOrderValues;
    }
}
