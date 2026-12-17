package it.gov.pagopa.pu.sil.exception.soap.transcoder;

import it.gov.pagopa.pu.sil.enums.SilFaults;
import it.gov.pagopa.pu.sil.exception.ExportFileServiceException;
import it.gov.pagopa.pu.sil.exception.IngestionFlowFileTypeValidationException;
import it.gov.pagopa.pu.sil.exception.soap.SoapFaultTranscoded;
import it.gov.pagopa.pu.sil.utils.ErrorCodeConstants;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class PuForOrganizationReconciliationExceptionTranscoder extends BaseSoapExceptionTranscoder {

  protected static final Map<String, SilFaults> errorCode2SilFault = Map.of(
    ErrorCodeConstants.ERROR_CODE_INVALID_FILE_VERSION, SilFaults.PIVOT_VERSIONE_TRACCIATO_NON_VALIDA,

    ErrorCodeConstants.ERROR_CODE_INVALID_DATE_FILTER_INTERVAL, SilFaults.PIVOT_INTERVALLO_DATE_NON_VALIDO,
    ErrorCodeConstants.ERROR_CODE_INVALID_DATE_FILTER_COMBINATION, SilFaults.PIVOT_INTERVALLO_DATE_NON_VALIDO,

    ErrorCodeConstants.ERROR_CODE_ASSESSMENT_NOT_FOUND, SilFaults.PIVOT_BOLLETTA_NON_TROVATA,
    ErrorCodeConstants.ERROR_CODE_PAYMENT_REPORTING_NOT_FOUND, SilFaults.PIVOT_NESSUNA_RENDICONTAZIONE_TROVATA,

    ErrorCodeConstants.ERROR_CODE_INVALID_MULTI_PARAMS_REQUEST, SilFaults.PIVOT_RICHIESTA_CON_PARAMETRI_MULTIPLI
  );

  public PuForOrganizationReconciliationExceptionTranscoder() {
    super(SilFaults.PIVOT_ENTE_NON_VALIDO, SilFaults.PIVOT_SYSTEM_ERROR, errorCode2SilFault);
  }

  @Override
  protected Logger getLogger() {
    return log;
  }

  @Override
  protected SoapFaultTranscoded transcodeSoapServiceExceptions(Exception exception) {
    if (exception instanceof IngestionFlowFileTypeValidationException iftve) {
      return new SoapFaultTranscoded(SilFaults.PIVOT_TIPO_FLUSSO_NON_VALIDO, "Tipo di flusso non valido: %s".formatted(iftve.getRejectedValue()));
    } else if (exception instanceof ExportFileServiceException efse) {
      SilFaults fault = null;
      if(ErrorCodeConstants.ERROR_CODE_INVALID_DEBT_POSITION_TYPE_ORG_CODE.equals(efse.getCode())) {
        fault = SilFaults.PIVOT_IDENTIFICATIVO_TIPO_DOVUTO_NON_VALIDO;
      } else if (ErrorCodeConstants.ERROR_CODE_INVALID_DEBT_POSITION_TYPE_ORG_STATUS.equals(efse.getCode())) {
        fault = SilFaults.PIVOT_IDENTIFICATIVO_TIPO_DOVUTO_NON_ABILITATO;
      }

      if(fault != null) {
        return new SoapFaultTranscoded(fault, fault.description() + ": " + efse.getMessage());
      }
    }

    return null;
  }
}
