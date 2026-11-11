package com.idear.fimpe.cau.application;

import com.idear.fimpe.cau.domain.CAUFilesGenerator;
import com.idear.fimpe.cau.domain.CAUNumberControl;
import com.idear.fimpe.cau.domain.CAURepository;
import com.idear.fimpe.cau.domain.CAUTransaction;
import com.idear.fimpe.cau.infraestructure.CAUFilesGeneratorXMLException;
import com.idear.fimpe.database.CommonRepository;
import com.idear.fimpe.enums.FimpeStatus;
import com.idear.fimpe.enums.OperationType;
import com.idear.fimpe.enums.PrefixFile;
import com.idear.fimpe.fimpetransport.FimpeCommand;
import com.idear.fimpe.fimpetransport.FimpeException;
import com.idear.fimpe.helpers.dates.DateHelper;
import com.idear.fimpe.helpers.files.FileManagerException;
import com.idear.fimpe.properties.PropertiesHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static com.idear.fimpe.enums.Device.CAU;
import static com.idear.fimpe.properties.PropertiesHelper.MAX_TRANSACTIONS_PER_FILE;

public class CAUSendService {
    private CAURepository CAURepository;
    private CommonRepository commonRepository;
    private CAUFilesGenerator CAUFilesGenerator;
    private FimpeCommand fimpeCommand;
    private int filesSent;
    private final String CAU_TABLE = "wTransAbono";

    private Logger logger = LoggerFactory.getLogger(CAUSendService.class);

    public CAUSendService(CAURepository CAURepository, CommonRepository commonRepository, CAUFilesGenerator CAUFilesGenerator) {
        this.CAURepository = CAURepository;
        this.commonRepository = commonRepository;
        this.CAUFilesGenerator = CAUFilesGenerator;
        fimpeCommand = new FimpeCommand();
    }

    public int executeSend() {
        logger.info("Iniciando proceso de revision de transacciones no pendientes de contestar");
        checkIfThereAreTransactionsWithNoAnswer();

        logger.info("-------- Inicia el envio de recargas CAU --------- ");
        executeRechargeSends();
        return filesSent;
    }

    private void executeRechargeSends() {
        try {
            LocalDateTime dateFinalLimitToSearch;
            LocalDateTime dateStartLimitToSearch;

            if (PropertiesHelper.MAKE_SEND_BASED_ON_PERIOD_OF_DATES) {
                dateStartLimitToSearch = PropertiesHelper.START_SEND_DATE;
                dateFinalLimitToSearch = PropertiesHelper.END_SEND_DATE;
            } else {
                dateFinalLimitToSearch = DateHelper.getYesterdayNoon();
                dateStartLimitToSearch =
                        DateHelper.convertDateToZeroTime(CAURepository.getOldestTransactionDateNonExported(
                                OperationType.RECHARGE_OK_CAU));
            }

            logger.info("Obteniendo lista de CAU");
            List<CAUNumberControl> CAUNumberControlList =
                    CAURepository.getCAUList();

            for (CAUNumberControl CAUNumberControl : CAUNumberControlList) {

                logger.info("Obteniendo transacciones del CAU {}", CAUNumberControl.getEstablishmentId());
                List<CAUTransaction> CAUTransactions =
                        CAURepository.getRechargeTransactions(
                                CAUNumberControl, dateStartLimitToSearch, dateFinalLimitToSearch);
                if (!CAUTransactions.isEmpty()) {
                    List<CAUTransaction> CAUTransactionsNewsOrWithError = CAUTransactions.stream()
                            .filter(transaction -> transaction.getFimpeStatus() == FimpeStatus.NOT_SENT || transaction.getFimpeStatus() == FimpeStatus.SENT_WITH_ERROR)
                            .collect(Collectors.toList());

                    if (!CAUTransactionsNewsOrWithError.isEmpty()) {
                        logger.info("Se encontraron {} transacciones nuevas o con error", CAUTransactionsNewsOrWithError.size());
                        makeSent(CAUNumberControl, CAUTransactionsNewsOrWithError, dateStartLimitToSearch, dateFinalLimitToSearch, PrefixFile.RECHARGE);
                    }

                    List<CAUTransaction> CAUTransactionsWithCardOutOfCatalog = CAUTransactions.stream()
                            .filter(transaction -> transaction.getFimpeStatus() == FimpeStatus.CARD_OUT_OF_CATALOG)
                            .collect(Collectors.toList());

                    if (!CAUTransactionsWithCardOutOfCatalog.isEmpty()) {
                        logger.info("Se encontraron {} transacciones con tarjeta fuera de catalogo", CAUTransactionsWithCardOutOfCatalog.size());
                        makeSent(CAUNumberControl, CAUTransactionsWithCardOutOfCatalog, dateStartLimitToSearch, dateFinalLimitToSearch, PrefixFile.RECHARGE);
                    }
                }
            }
        } catch (Exception e) {
            logger.error(e.getMessage());
        }
    }

    private void makeSent(CAUNumberControl CAUNumberControl, List<CAUTransaction> CAUTransactions,
                          LocalDateTime dateStartLimitToSearch, LocalDateTime dateFinalLimitToSearch,
                          PrefixFile prefixFile) {
        try {
            //Hace diferentes paquetes segun el maximo de transacciones
            List<CAUNumberControl> CAUNumberControlExtraPackages =
                    CAUNumberControl.getCAUNumberControlList(CAUTransactions, MAX_TRANSACTIONS_PER_FILE);

            for (CAUNumberControl CAUNumberControlPackage : CAUNumberControlExtraPackages) {

                CAUNumberControlPackage.setCutDate(LocalDateTime.now());
                CAUNumberControlPackage.setInitialCutDate(dateStartLimitToSearch);
                CAUNumberControlPackage.setFinalCutDate(dateFinalLimitToSearch);
                CAUNumberControlPackage.setCutId(commonRepository.getFoilCut());

                CAUNumberControlPackage.calculateNumberControlRecharge();

                logger.info("Generando archivo para el CAU {}", CAUNumberControlPackage.getEstablishmentId());
                CAUFilesGenerator.generateFiles(CAUNumberControlPackage, prefixFile);

                fimpeCommand.setFileCC(CAUFilesGenerator.getNumberControlFile());
                fimpeCommand.setFileDAT(CAUFilesGenerator.getDataFile());
                fimpeCommand.setRouteId(CAUNumberControlPackage.getRouteIdDescription());

                fimpeCommand.uploadFiles();

                logger.info("Actualizando envios ");
                CAURepository.updateTransactionsSent(CAUNumberControlPackage);
                logger.info("Insertando corte nuevo");
                commonRepository.insertFoilCut(CAUNumberControlPackage.getCutId(), CAU.name(), CAU_TABLE);

                logger.info("archivos {} y {} enviados correctamente",
                        CAUFilesGenerator.getNumberControlFile().getFileName().toString(),
                        CAUFilesGenerator.getDataFile().getFileName().toString());
                filesSent++;
            }

        } catch (SQLException e) {
            logger.error("Error al intentar obtener informacion para envio del CAU ", e);
        } catch (CAUFilesGeneratorXMLException e) {
            logger.error("Error al intentar generar los archivos", e);
        } catch (FileManagerException | FimpeException e) {
            logger.error("Error al intentar subir los archivos ", e);
        }
    }


    private void checkIfThereAreTransactionsWithNoAnswer() {
        List<Long> packagesIds = CAURepository.getPackagesWithNoAnswer(PropertiesHelper.DAYS_TO_CONSIDER_NO_ANSWER);
        if (!packagesIds.isEmpty()) {
            logger.info("Se encontraron {} paquetes sin respuesta de FIMPE, se actualizaran para reenvio", packagesIds.size());
            CAURepository.updatePackagesWithNoAnswerAsNews(packagesIds);
        }
    }
}
