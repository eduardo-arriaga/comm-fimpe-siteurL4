package com.idear.fimpe.cau.domain;

import com.idear.fimpe.properties.PropertiesHelper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.idear.fimpe.enums.Product.BPD1;
import static com.idear.fimpe.enums.Product.BPD2;

public class CAUNumberControl {
    private Long cutId;
    private LocalDateTime cutDate;
    private LocalDateTime initialCutDate;
    private LocalDateTime finalCutDate;
    private Long establishmentId;
    private String deviceId;
    private String eurId;
    private String routeIdDescription;
    private String stationId;
    private Integer totalRecords;
    private Float totalAmmountRecords;
    private Integer totalCardSales;
    private Float totalAmmountCardSales;
    private Integer totalRecharges;
    private Float totalAmmountRecharges;
    private String technologicProviderId;
    private Integer totalBPDs;
    private List<CAUTransaction> CAUTransactions;

    public CAUNumberControl(Long establishmentId,  String deviceId, String stationId, String routeDescription, String eurId ) {
        this.establishmentId = establishmentId;
        this.stationId = stationId;
        this.deviceId = deviceId;
        this.routeIdDescription = routeDescription;
        this.eurId = eurId;
        this.totalAmmountRecords = 0F;
        this.totalBPDs = 0;
    }

    public void calculateNumberControlRecharge(){
        totalRecords = CAUTransactions.size();
        technologicProviderId = PropertiesHelper.TECHNOLOGIC_PROVIDER_ID;

        for (CAUTransaction transaction: CAUTransactions) {
            totalAmmountRecords += transaction.getTransactionAmmount();

        }

        totalRecharges = totalRecords;
        totalAmmountRecharges = totalAmmountRecords;
        totalCardSales = 0;
        totalAmmountCardSales = 0F;
    }

    public void setCAUTransactions(List<CAUTransaction> CAUTransactions) {
        this.CAUTransactions = CAUTransactions;
    }

    public Long getCutId() {
        return cutId;
    }

    public void setCutId(Long cutId) {
        this.cutId = cutId;
    }

    public LocalDateTime getCutDate() {
        return cutDate;
    }

    public void setCutDate(LocalDateTime cutDate) {
        this.cutDate = cutDate;
    }

    public LocalDateTime getInitialCutDate() {
        return initialCutDate;
    }

    public void setInitialCutDate(LocalDateTime initialCutDate) {
        this.initialCutDate = initialCutDate;
    }

    public LocalDateTime getFinalCutDate() {
        return finalCutDate;
    }

    public void setFinalCutDate(LocalDateTime finalCutDate) {
        this.finalCutDate = finalCutDate;
    }

    public Long getEstablishmentId() {
        return establishmentId;
    }

    public void setEstablishmentId(Long establishmentId) {
        this.establishmentId = establishmentId;
    }

    public String getEurId() {
        return eurId;
    }

    public void setEurId(String eurId) {
        this.eurId = eurId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }
    public String getStationId() {
        return stationId;
    }

    public Integer getTotalRecords() {
        return totalRecords;
    }

    public Float getTotalAmmountRecords() {
        return totalAmmountRecords;
    }

    public Integer getTotalCardSales() {
        return totalCardSales;
    }

    public Float getTotalAmmountCardSales() {
        return totalAmmountCardSales;
    }

    public Integer getTotalRecharges() {
        return totalRecharges;
    }

    public Float getTotalAmmountRecharges() {
        return totalAmmountRecharges;
    }

    public String getTechnologicProviderId() {
        return technologicProviderId;
    }

    public Integer getTotalBPDs() {
        return totalBPDs;
    }

    public List<CAUTransaction> getCAUTransactions() {
        return CAUTransactions;
    }

    public String getRouteIdDescription() {
        return routeIdDescription;
    }

    public void setRouteIdDescription(String routeIdDescription) {
        this.routeIdDescription = routeIdDescription;
    }

    public List<CAUNumberControl> getCAUNumberControlList(List<CAUTransaction> CAUTransactions, int maxTransactions){
        List<CAUNumberControl> CAUNumberControlList = new ArrayList<>();

        if(CAUTransactions.size() > maxTransactions){

            int totalPackages = CAUTransactions.size() / maxTransactions;
            int residuo = CAUTransactions.size() % maxTransactions;

            if(residuo > 0)
                totalPackages++;

            int indexLow = 0;
            int indexHigh = maxTransactions;

            for (int i = 0; i < totalPackages; i++) {
                if(i == totalPackages - 1) //Si esta en el ultimo paquete
                    indexHigh =  indexLow + residuo; //Si son 186 y debe obetener las ultimas 6 que quedan

                CAUNumberControl CAUNumberControlAux = new CAUNumberControl(establishmentId, deviceId,  stationId, routeIdDescription, eurId);
                List<CAUTransaction> CAUTransactionsAux = CAUTransactions.subList(indexLow, indexHigh);
                CAUNumberControlAux.setCAUTransactions(CAUTransactionsAux);
                CAUNumberControlList.add(CAUNumberControlAux);
                indexLow = indexHigh;
                indexHigh += maxTransactions;
            }
        }else{
            CAUNumberControl CAUNumberControl = new CAUNumberControl(establishmentId, deviceId,  stationId, routeIdDescription, eurId);
            CAUNumberControl.setCAUTransactions(CAUTransactions);
            CAUNumberControlList.add(CAUNumberControl);
        }
        return CAUNumberControlList;
    }
}
