package it.gov.pagopa.pu.sil.service.inbound.payments.querypayments;

import it.gov.pagopa.pu.auth.dto.generated.UserInfo;
import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionStatus;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentStatus;
import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationStatus;
import it.gov.pagopa.pu.sil.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.sil.dto.generated.PaymentStatusResponseDTO;
import it.gov.pagopa.pu.sil.dto.generated.QueryPaymentStatusType;
import it.gov.pagopa.pu.sil.dto.generated.ReceiptWithAdditionalNodeDataDTO;
import it.gov.pagopa.pu.sil.exception.common.InvalidValueException;
import it.gov.pagopa.pu.sil.mapper.ReceiptMapper;
import it.gov.pagopa.pu.sil.service.AuthorizationServiceTest;
import it.gov.pagopa.pu.sil.service.inbound.payments.debtposition.DebtPositionInstallmentFacadeService;
import it.gov.pagopa.pu.sil.service.inbound.payments.receipt.ReceiptService;
import it.gov.pagopa.pu.sil.utils.ErrorCodeConstants;
import it.gov.pagopa.pu.sil.utils.TestUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.co.jemos.podam.api.PodamFactory;

import java.util.List;
import java.util.Optional;

import static it.gov.pagopa.pu.sil.dto.generated.QueryPaymentStatusType.INSTALLMENT_ID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueryPaymentsServiceTest {

  @InjectMocks
  private QueryPaymentsService service;

  @Mock
  private DebtPositionInstallmentFacadeService debtPositionInstallmentFacadeServiceMock;
  @Mock
  private ReceiptMapper receiptMapperMock;
  @Mock
  private OrganizationService organizationServiceMock;
  @Mock
  private ReceiptService receiptServiceMock;

  private final PodamFactory podamFactory = TestUtils.getPodamFactory();

  private String accessToken;
  private UserInfo userInfo;
  private Organization org;
  private PaymentStatusRequest request;
  private List<Pair<DebtPositionDTO, InstallmentDTO>> pairList;

  @BeforeEach
  void init() {
    accessToken = "accessToken";
    org = podamFactory.manufacturePojo(Organization.class);
    org.setStatus(OrganizationStatus.ACTIVE);
    userInfo = AuthorizationServiceTest.buildAdminUser(org.getOrganizationId(), org.getOrgFiscalCode(), org.getIpaCode());
    DebtPositionDTO dp = podamFactory.manufacturePojo(DebtPositionDTO.class);
    dp.setOrganizationId(org.getOrganizationId());
    dp.setStatus(DebtPositionStatus.PAID);
    InstallmentDTO inst = dp.getPaymentOptions().getFirst().getInstallments().getFirst();
    inst.setInstallmentId(1L);
    inst.setStatus(InstallmentStatus.PAID);
    pairList = List.of(Pair.of(dp, inst));
  }

  @ParameterizedTest
  @EnumSource(QueryPaymentStatusType.class)
  void testProcessRequestOk(QueryPaymentStatusType idType) {
    // Given
    byte[] encodedReceipt = "encodedReceipt".getBytes();
    InstallmentDTO installment = pairList.getFirst().getRight();
    String idParam = switch (idType) {
      case INSTALLMENT_ID -> installment.getInstallmentId().toString();
      case IUD -> installment.getIud();
      case NOTICE_NUMBER -> installment.getIuv();
    };
    ReceiptWithAdditionalNodeDataDTO receiptDTO = podamFactory.manufacturePojo(ReceiptWithAdditionalNodeDataDTO.class);
    request = new PaymentStatusRequest(org.getIpaCode(), idType, idParam, true);
    PaymentStatusResponseDTO expectedResponse = new PaymentStatusResponseDTO()
      .status(InstallmentStatus.PAID)
      .receipt(receiptDTO)
      .receiptBytes(encodedReceipt)
      .paymentId(installment.getInstallmentId().toString())
      .lastUpdateDateTime(installment.getUpdateDate());

    when(organizationServiceMock.getOrganizationById(org.getOrganizationId(), accessToken)).thenReturn(Optional.of(org));
    when(debtPositionInstallmentFacadeServiceMock.fetch(request, org, accessToken))
      .thenReturn(pairList);
    when(receiptMapperMock.map2ReceiptWithAdditionalNodeDataDTO(installment, accessToken)).thenReturn(receiptDTO);
    when(receiptServiceMock.getReceiptById(installment.getReceiptId(), org.getOrganizationId(), accessToken)).thenReturn(encodedReceipt);
    // When
    PaymentStatusResponseDTO result = service.processRequest(request, userInfo, accessToken);
    // Then
    assertNotNull(result);
    assertEquals(expectedResponse, result);
  }

  @Test
  void testProcessRequestException() {
    // Given
    request = new PaymentStatusRequest(org.getIpaCode(), INSTALLMENT_ID, "invalidSessionId", true);

    when(organizationServiceMock.getOrganizationById(org.getOrganizationId(), accessToken)).thenReturn(Optional.of(org));
    when(debtPositionInstallmentFacadeServiceMock.fetch(request, org, accessToken)).thenReturn(List.of());
    // When
    InvalidValueException ex = assertThrows(InvalidValueException.class, () -> service.processRequest(request, userInfo, accessToken));
    // Then
    assertEquals(ErrorCodeConstants.ERROR_CODE_INVALID_ID_SESSION, ex.getCode());
  }

  @Test
  void testProcessRequestUnpaidInstallment() {
    // Given
    InstallmentDTO unpaidInstallment = pairList.getFirst().getRight();
    unpaidInstallment.setStatus(InstallmentStatus.UNPAID);
    request = new PaymentStatusRequest(org.getIpaCode(), INSTALLMENT_ID, unpaidInstallment.getInstallmentId().toString(), true);
    PaymentStatusResponseDTO expectedResponse = new PaymentStatusResponseDTO()
      .status(InstallmentStatus.UNPAID)
      .paymentId(unpaidInstallment.getInstallmentId().toString())
      .lastUpdateDateTime(unpaidInstallment.getUpdateDate());

    when(organizationServiceMock.getOrganizationById(org.getOrganizationId(), accessToken)).thenReturn(Optional.of(org));
    when(debtPositionInstallmentFacadeServiceMock.fetch(request, org, accessToken)).thenReturn(pairList);
    // When
    PaymentStatusResponseDTO result = service.processRequest(request, userInfo, accessToken);
    // Then
    assertEquals(expectedResponse, result);
  }

  @Test
  void testProcessRequestExpiredInstallment() {
    // Given
    InstallmentDTO expiredInstallment = pairList.getFirst().getRight();
    expiredInstallment.setStatus(InstallmentStatus.EXPIRED);
    request = new PaymentStatusRequest(org.getIpaCode(), INSTALLMENT_ID, expiredInstallment.getInstallmentId().toString(), true);
    PaymentStatusResponseDTO expectedResponse = new PaymentStatusResponseDTO()
      .status(InstallmentStatus.EXPIRED)
      .paymentId(expiredInstallment.getInstallmentId().toString())
      .lastUpdateDateTime(expiredInstallment.getUpdateDate());

    when(organizationServiceMock.getOrganizationById(org.getOrganizationId(), accessToken)).thenReturn(Optional.of(org));
    when(debtPositionInstallmentFacadeServiceMock.fetch(request, org, accessToken)).thenReturn(pairList);
    // When
    PaymentStatusResponseDTO result = service.processRequest(request, userInfo, accessToken);
    // Then
    assertEquals(expectedResponse, result);
  }

  @Test
  void testProcessRequestUnpayableInstallment() {
    // Given
    InstallmentDTO unpayableInstallment = pairList.getFirst().getRight();
    unpayableInstallment.setStatus(InstallmentStatus.UNPAYABLE);
    request = new PaymentStatusRequest(org.getIpaCode(), INSTALLMENT_ID, unpayableInstallment.getInstallmentId().toString(), true);
    PaymentStatusResponseDTO expectedResponse = new PaymentStatusResponseDTO()
      .status(InstallmentStatus.UNPAYABLE)
      .paymentId(unpayableInstallment.getInstallmentId().toString())
      .lastUpdateDateTime(unpayableInstallment.getUpdateDate());

    when(organizationServiceMock.getOrganizationById(org.getOrganizationId(), accessToken)).thenReturn(Optional.of(org));
    when(debtPositionInstallmentFacadeServiceMock.fetch(request, org, accessToken)).thenReturn(pairList);
    // When
    PaymentStatusResponseDTO result = service.processRequest(request, userInfo, accessToken);
    // Then
    assertEquals(expectedResponse, result);
  }
}
