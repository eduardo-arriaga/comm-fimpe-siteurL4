package com.idear.fimpe.cau.infraestructure;

import com.idear.fimpe.cau.domain.CAUNumberControl;
import com.idear.fimpe.cau.domain.CAUReportRecord;
import com.idear.fimpe.cau.domain.CAURepository;
import com.idear.fimpe.cau.domain.CAUTransaction;
import com.idear.fimpe.database.SQLServerDatabaseConnection;
import com.idear.fimpe.enums.FimpeStatus;
import com.idear.fimpe.enums.OperationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.idear.fimpe.enums.FimpeStatus.*;
import static com.idear.fimpe.enums.OperationType.RECHARGE_OK_CAU;

public class CAUSQLServerRepository implements CAURepository {
    Logger logger = LoggerFactory.getLogger(CAUSQLServerRepository.class);

    @Override
    public LocalDateTime getOldestTransactionDateNonExported(OperationType operationType) {
        String query = "" +
                "SELECT MIN(FechaHora) " +
                "FROM wTransAbono " +
                "WHERE estado_respuesta_fimpe IN(?, ?, ?) " +
                "AND TipoMovimiento = ?";
        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setInt(1, NOT_SENT.getValue());
                preparedStatement.setInt(2, SENT_WITH_ERROR.getValue());
                preparedStatement.setInt(3, CARD_OUT_OF_CATALOG.getValue());
                preparedStatement.setInt(4, operationType.getValue());

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    if (resultSet.next()) {
                        return resultSet.getTimestamp(1).toLocalDateTime();
                    }
                }
            }
        } catch (SQLException ex) {
            logger.error("Error al intentar conseguir la fecha de la transaccion de recarga del CAU mas vieja no enviada a FIMPE", ex);
        } catch (NullPointerException ex) {
            logger.error("Sin fecha incial o no hay transacciones para enviar");
        }

        return LocalDateTime.now();
    }

    @Override
    public List<CAUNumberControl> getCAUList() {
        List<CAUNumberControl> CAUNumberControlList = new ArrayList<>();
        String query = "" +
                "SELECT idEstablecimiento, idDispositivoFimpe, idEstacionFimpe, idCorredor, idSIR " +
                "FROM cEstablecimientos " +
                "WHERE estaActivo = 1";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        Long establishmentId = resultSet.getLong("idEstablecimiento");
                        String deviceId = resultSet.getString("idDispositivoFimpe");
                        String stationId = resultSet.getString("idEstacionFimpe");
                        String eurId = resultSet.getString("idSIR");
                        String routeDescription = resultSet.getString("idCorredor");
                        CAUNumberControlList.add(new CAUNumberControl(establishmentId, deviceId, stationId, routeDescription, eurId));
                    }
                }
            }
        } catch (SQLException ex) {
            logger.error("Error al intentar conseguir autobuses - CAU ", ex);
        }

        return CAUNumberControlList;
    }

    @Override
    public List<CAUTransaction> getRechargeTransactions(CAUNumberControl CAUNumberControl, LocalDateTime startDate, LocalDateTime endDate) {
        List<CAUTransaction> CAUTransactionsList = new ArrayList<>();
        String query = "" +
                "SELECT " +
                "IdTransAbono, " +
                "FechaHora," +
                "CodigoFisico," +
                "Producto," +
                "Monto," +
                "SaldoInicial," +
                "Saldo," +
                "idSAM," +
                "contSAM," +
                "FolioTarjeta," +
                "estado_respuesta_fimpe " +
                "FROM wTransAbono " +
                "WHERE idEstablecimiento  = ? " +
                "AND FechaHora BETWEEN ? AND ? " +
                "AND TipoMovimiento = ? " +
                "AND estado_respuesta_fimpe IN(?, ?, ?)";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setLong(1, CAUNumberControl.getEstablishmentId());
                preparedStatement.setTimestamp(2, Timestamp.valueOf(startDate));
                preparedStatement.setTimestamp(3, Timestamp.valueOf(endDate));
                preparedStatement.setInt(4, RECHARGE_OK_CAU.getValue());
                preparedStatement.setInt(5, NOT_SENT.getValue());
                preparedStatement.setInt(6, SENT_WITH_ERROR.getValue());
                preparedStatement.setInt(7, CARD_OUT_OF_CATALOG.getValue());

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        Long transactionId = resultSet.getLong("IdTransAbono");
                        LocalDateTime transactionDate = resultSet.getTimestamp("FechaHora").toLocalDateTime();
                        String serialCard = resultSet.getString("CodigoFisico");
                        String product = resultSet.getString("Producto");
                        Float transactionAmmount = Math.abs(resultSet.getFloat("Monto"));
                        Float initialBalance = Math.abs(resultSet.getFloat("SaldoInicial"));
                        Float finalBalance = Math.abs(resultSet.getFloat("Saldo"));
                        Float initialBPD =0F;
                        Float finalBPD = 0F;
                        String samId = resultSet.getString("idSAM");
                        String samTransactionCounter = resultSet.getString("contSAM");
                        Long cardTransactionCounter = resultSet.getLong("FolioTarjeta");
                        Integer debitType = 0;
                        FimpeStatus fimpeStatus = FimpeStatus.getFimpeStatus(resultSet.getInt("estado_respuesta_fimpe"));

                        CAUTransaction transaction = new CAUTransaction(transactionId, transactionDate, serialCard,
                                product, transactionAmmount, initialBalance, finalBalance, initialBPD, finalBPD, samId, samTransactionCounter,
                                cardTransactionCounter, debitType, fimpeStatus);

                        CAUTransactionsList.add(transaction);
                    }
                    return CAUTransactionsList;
                }
            }
        } catch (SQLException ex) {
            logger.error("Error al intentar conseguir las transacciones de recarga del CAU", ex);
        }
        return CAUTransactionsList;
    }

    @Override
    public void updateTransactionsSent(CAUNumberControl CAUNumberControl) throws SQLException {
        String query = "" +
                "UPDATE " +
                "wTransAbono " +
                "SET " +
                "folio_corte_fimpe = ?, " +
                "fecha_envio_fimpe = ?, " +
                "estado_respuesta_fimpe = ? " +
                "WHERE IdTransAbono = ?";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                for (CAUTransaction CAUTransaction : CAUNumberControl.getCAUTransactions()) {
                    preparedStatement.setLong(1, CAUNumberControl.getCutId());
                    preparedStatement.setTimestamp(2, Timestamp.valueOf(CAUNumberControl.getCutDate()));
                    preparedStatement.setInt(3, SENT_AND_PENDIENT.getValue());
                    preparedStatement.setLong(4, CAUTransaction.getTransactionId());
                    preparedStatement.addBatch();
                }
                int transactionsUpdated = preparedStatement.executeBatch().length;
                logger.info("{} transacciones actualizadas de {}", transactionsUpdated,  CAUNumberControl.getCAUTransactions().size());
            }
        } catch (SQLException ex) {
            throw new SQLException("El folio de corte no pudo ser obtenido", ex);
        }
    }

    @Override
    public void updateSuccessfulAckReceived(Long folioCut, LocalDateTime receivedDate, String fileName) throws SQLException {
        String query = "" +
                "UPDATE " +
                "wTransAbono " +
                "SET " +
                "fecha_respuesta_fimpe = ?, " +
                "archivo_fimpe = ?, " +
                "estado_respuesta_fimpe = ? " +
                "WHERE folio_corte_fimpe = ?";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setTimestamp(1, Timestamp.valueOf(receivedDate));
                preparedStatement.setString(2, fileName);
                preparedStatement.setInt(3, SENT_OK.getValue());
                preparedStatement.setLong(4, folioCut);
                preparedStatement.execute();
            }
        }
    }

    @Override
    public void updateErrorAckReceived(Long folioCut, LocalDateTime receivedDate) throws SQLException {
        String query = "" +
                "UPDATE " +
                "wTransAbono " +
                "SET " +
                "estado_respuesta_fimpe = ?," +
                "fecha_respuesta_fimpe = ? " +
                "WHERE folio_corte_fimpe = ?";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setInt(1, SENT_WITH_ERROR.getValue());
                preparedStatement.setTimestamp(2, Timestamp.valueOf(receivedDate));
                preparedStatement.setLong(3, folioCut);
                preparedStatement.execute();
            }
        }
    }

    @Override
    public List<CAUReportRecord> getCAUReportRecords(LocalDateTime startDate, LocalDateTime endDate) {
        List<CAUReportRecord> CAUReportRecordList = new ArrayList<>();
        String query = "" +
                "SELECT DISTINCT e.idDispositivoFimpe, e.Descripcion " +
                "FROM cEstablecimientos e " +
                "INNER JOIN wTransAbono t " +
                "ON e.idEstablecimiento = t.idEstablecimiento " +
                "AND t.fecha_envio_fimpe BETWEEN ? AND ?";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setTimestamp(1, Timestamp.valueOf(startDate));
                preparedStatement.setTimestamp(2, Timestamp.valueOf(endDate));

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        Long establishmentId = resultSet.getLong("idDispositivoFimpe");
                        String establishmentDescription = resultSet.getString("Descripcion");
                        CAUReportRecordList.add(new CAUReportRecord(establishmentId, establishmentDescription));
                    }
                }
            }
        } catch (SQLException ex) {
            logger.error("No se pudo conseguir informacion para el reporte del CAU", ex);
        }
        return CAUReportRecordList;
    }

    @Override
    public void collectCAUReportRecordInfo(List<CAUReportRecord> CAUReportRecordList, LocalDateTime startDate, LocalDateTime endDate) {
        for (CAUReportRecord CAUReportRecord : CAUReportRecordList) {
            collectCAUReportRecordPerType(startDate, endDate, CAUReportRecord);
        }
    }

    private void collectCAUReportRecordPerType(LocalDateTime startDate, LocalDateTime endDate,
                                               CAUReportRecord CAUReportRecord) {
        String query = "" +
                "SELECT " +
                "COUNT(*) as transacciones," +
                "estado_respuesta_fimpe " +
                "FROM wTransAbono " +
                "WHERE fecha_envio_fimpe BETWEEN ? AND ? " +
                "AND TipoMovimiento IN(?) " +
                "AND estado_respuesta_fimpe IN(?, ?) " +
                "AND idEstablecimiento = ? " +
                "GROUP BY estado_respuesta_fimpe";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setTimestamp(1, Timestamp.valueOf(startDate));
                preparedStatement.setTimestamp(2, Timestamp.valueOf(endDate));
                preparedStatement.setInt(3, RECHARGE_OK_CAU.getValue());
                preparedStatement.setInt(4, SENT_OK.getValue());
                preparedStatement.setInt(5, SENT_WITH_ERROR.getValue());
                preparedStatement.setLong(6, CAUReportRecord.getEstablishmentId());
                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        int transactions = resultSet.getInt("transacciones");
                        int fimpeStatus = resultSet.getInt("estado_respuesta_fimpe");

                        if (fimpeStatus == SENT_OK.getValue()) {
                            CAUReportRecord.setRechargeRecordsOk(transactions);
                        }
                        if (fimpeStatus == SENT_WITH_ERROR.getValue()) {
                            CAUReportRecord.setRechargeRecordsError(transactions);
                        }
                    }
                }
            }

        } catch (SQLException ex) {
            logger.error("No se pudo establecer conexion con la Base de datos", ex);
        }
    }

    @Override
    public List<Long> getPackagesWithNoAnswer(int daysToConsiderNoAnswer) {
        List<Long> packagesWithNoAnswer = new ArrayList<>();

        String query = "" +
                "SELECT DISTINCT folio_corte_fimpe " +
                "FROM wTransAbono  " +
                "WHERE estado_respuesta_fimpe  = ? " +
                "AND DATEADD(DAY, ?, fecha_envio_fimpe) <= GETDATE()";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                preparedStatement.setInt(1, SENT_AND_PENDIENT.getValue());
                preparedStatement.setInt(2, daysToConsiderNoAnswer);

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()) {
                        Long packageId = resultSet.getLong("folio_corte_fimpe");
                        packagesWithNoAnswer.add(packageId);
                    }
                }
            }
        } catch (SQLException ex) {
            logger.error("No se pudo conseguir informacion sobre los paquetes que han siguen pendientes de respuesta", ex);
        }
        return packagesWithNoAnswer;
    }

    @Override
    public void updatePackagesWithNoAnswerAsNews(List<Long> packagesIds) {
        String query = "" +
                "UPDATE IdTransAbono " +
                "SET estado_respuesta_fimpe = ? " +
                "WHERE folio_corte_fimpe = ? ";

        try (Connection connection = SQLServerDatabaseConnection.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(query)) {
                for (Long packageId : packagesIds) {
                    preparedStatement.setInt(1, NOT_SENT.getValue());
                    preparedStatement.setLong(2, packageId);
                    preparedStatement.addBatch();
                }
                int transactionsUpdated = preparedStatement.executeBatch().length;
                logger.info("{} paquetes actualizados para reenvio", transactionsUpdated);
            }
        } catch (SQLException ex) {
            logger.error("No se pudo actualizar los paquetes para reenvio", ex);
        }
    }
}
