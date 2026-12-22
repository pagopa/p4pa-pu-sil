package it.gov.pagopa.pu.sil.mapper;

import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentDTO;
import it.gov.pagopa.pu.sil.exception.common.InvalidValueException;
import it.gov.pagopa.pu.sil.utils.Constants;
import it.gov.pagopa.pu.sil.utils.ErrorCodeConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class SessionIdMapper {

  public String mapDebtPositionsToSessionId(List<DebtPositionDTO> debtPositions) {
    return debtPositions.stream()
      .flatMap(dp -> dp.getPaymentOptions().stream())
      .flatMap(option -> option.getInstallments().stream())
      .map(InstallmentDTO::getInstallmentId)
      .map(String::valueOf)
      .collect(Collectors.joining(Constants.SESSION_ID_SEPARATOR));
  }

  public List<Long> mapSessionIdToInstallmentIds(String sessionId) {
    try{
      return Stream.of(sessionId.split(Constants.SESSION_ID_SEPARATOR))
        .map(Long::parseLong)
        .toList();
    } catch (NullPointerException | NumberFormatException e) {
      log.debug("Invalid sessionId: {}", sessionId, e);
      throw new InvalidValueException(ErrorCodeConstants.ERROR_CODE_INVALID_ID_SESSION, "Invalid id session");
    }

  }
}
