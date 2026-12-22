package it.gov.pagopa.pu.sil.service.inbound.payments.querypayments.soap;

import it.gov.pagopa.pu.auth.dto.generated.AccessToken;
import it.gov.pagopa.pu.auth.dto.generated.LimitedTokenRequest;
import it.gov.pagopa.pu.auth.dto.generated.UserInfo;
import it.gov.pagopa.pu.debtpositions.dto.generated.*;
import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationStatus;
import it.gov.pagopa.pu.sil.connector.auth.AuthnService;
import it.gov.pagopa.pu.sil.connector.debtpositions.DebtPositionService;
import it.gov.pagopa.pu.sil.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.sil.exception.common.InvalidValueException;
import it.gov.pagopa.pu.sil.mapper.PagatiMapper;
import it.gov.pagopa.pu.sil.service.AuthorizationService;
import it.gov.pagopa.pu.sil.service.inbound.payments.debtposition.DebtPositionCheckoutService;
import it.gov.pagopa.pu.sil.service.inbound.payments.receipt.ReceiptService;
import it.veneto.regione.pagamenti.ente.PaaSILChiediStoricoPagamenti;
import it.veneto.regione.pagamenti.ente.PaaSILChiediStoricoPagamentiRisposta;
import it.veneto.regione.pagamenti.ente.PaaSILStoricoPagamenti;
import it.veneto.regione.schemas._2012.pagamenti.ente.CtIdentificativoUnivocoPersonaFG;
import it.veneto.regione.schemas._2012.pagamenti.ente.StTipoIdentificativoUnivocoPersFG;
import jakarta.activation.DataHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Optional;

import static it.gov.pagopa.pu.sil.service.inbound.payments.querypayments.AbstractDebtorQueryPaymentService.PU_BFF_APP_NAME;
import static it.gov.pagopa.pu.sil.service.inbound.payments.querypayments.AbstractDebtorQueryPaymentService.RESOURCE_RECEIPT;
import static it.gov.pagopa.pu.sil.utils.Constants.EXCLUDED_DEBT_POSITION_TYPE_CODES;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaaSILChiediStoricoPagamentiServiceTest {

  @Mock private DebtPositionService debtPositionServiceMock;
  @Mock private OrganizationService organizationServiceMock;
  @Mock private AuthorizationService authorizationServiceMock;
  @Mock private ReceiptService receiptServiceMock;
  @Mock private PagatiMapper pagatiMapperMock;
  @Mock private DebtPositionCheckoutService debtPositionCheckoutServiceMock;
  @Mock private AuthnService authnServiceMock;

  private PaaSILChiediStoricoPagamentiService service;

  @BeforeEach
  void setUp() {
    service = new PaaSILChiediStoricoPagamentiService(
      "http://test-url",
      debtPositionServiceMock,
      organizationServiceMock,
      authorizationServiceMock,
      debtPositionCheckoutServiceMock,
      receiptServiceMock,
      pagatiMapperMock,
      authnServiceMock
    );
  }


  @AfterEach
  void verifyNoMoreInteractions() {
    Mockito.verifyNoMoreInteractions(
      debtPositionServiceMock,
      organizationServiceMock,
      authorizationServiceMock,
      debtPositionCheckoutServiceMock,
      receiptServiceMock,
      pagatiMapperMock,
      authnServiceMock
    );
  }

  @ParameterizedTest
  @ValueSource(booleans =  {true, false})
  void givenValidRequestWhenProcessRequestThenBuildsPaymentsHistory(boolean useIpaCode) throws Exception {
    // Given
    String orgIpaCode = useIpaCode ? "IPA123" : null;
    String accessToken = "token";
    String orgAccessToken = "orgAccessToken";
    long orgId = 42L;
    Long brokerId = 100L;
    List<String> debtPositionTypeOrgCodesToExclude = EXCLUDED_DEBT_POSITION_TYPE_CODES;

    AccessToken limitedScopeToken = AccessToken.builder()
      .accessToken("limited-token")
      .tokenType("typ")
      .expiresIn(24 * 60 * 60)
      .build();

    PaaSILChiediStoricoPagamenti request = new PaaSILChiediStoricoPagamenti();
    request.setCodIpaEnte(orgIpaCode);

    CtIdentificativoUnivocoPersonaFG idFG = new CtIdentificativoUnivocoPersonaFG();
    idFG.setCodiceIdentificativoUnivoco("RSSMRA80A01H501U");
    idFG.setTipoIdentificativoUnivoco(StTipoIdentificativoUnivocoPersFG.F);
    request.setIdentificativoUnivocoPersonaFG(idFG);

    XMLGregorianCalendar dataFrom = toXmlCal(ZonedDateTime.of(2025, 1, 1, 0, 0, 0, 0, ZoneId.systemDefault()));
    XMLGregorianCalendar dataTo = toXmlCal(ZonedDateTime.of(2025, 1, 31, 23, 59, 59, 0, ZoneId.systemDefault()));
    request.setDataFrom(dataFrom);
    request.setDataTo(dataTo);

    UserInfo userInfo = new UserInfo();
    userInfo.setBrokerId(brokerId);

    Organization org = new Organization();
    org.setOrganizationId(orgId);
    org.setOrgName("Comune di Test");
    org.setOrgFiscalCode("11111111111");
    org.setStatus(OrganizationStatus.ACTIVE);
    org.setBrokerId(brokerId);
    org.setIpaCode(Optional.ofNullable(orgIpaCode).orElse("orgIpaCode"));

    InstallmentDTO installment = new InstallmentDTO();
    installment.setReceiptId(1001L);

    PersonDTO debtor = new PersonDTO();
    debtor.setFiscalCode("RSSMRA80A01H501U");
    debtor.setFullName("Mario Rossi");
    debtor.setAddress("Via Roma 1");
    debtor.setCivic("1");
    debtor.setPostalCode("00100");
    debtor.setLocation("Roma");
    debtor.setProvince("RM");
    debtor.setNation("IT");
    debtor.setEmail("mario.rossi@example.com");
    debtor.setEntityType(PersonEntityType.F);
    installment.setDebtor(debtor);
    installment.setIud("IUD-001");
    installment.setLegacyPaymentMetadata("MBDAAA|MBDBBB");
    installment.setStatus(InstallmentStatus.PAID);

    TransferDTO transfer = new TransferDTO();
    transfer.setTransferIndex(1);
    transfer.setAmountCents(12345L);
    transfer.setRemittanceInformation("Causale versamento");
    transfer.setMbdAttachment("allegato-mbd");
    installment.setTransfers(List.of(transfer));

    PaymentOptionDTO paymentOption = new PaymentOptionDTO();
    paymentOption.setInstallments(List.of(installment));

    DebtPositionDTO dp = new DebtPositionDTO();
    dp.setOrganizationId(orgId);
    dp.setPaymentOptions(List.of(paymentOption));

    byte[] marshalledReceipt = "receipt".getBytes(StandardCharsets.UTF_8);
    byte[] pagatiBytes = "pagati".getBytes(StandardCharsets.UTF_8);
    String expectedReceiptUrl = String.format("http://test-url/organization/%d/receipts/%d/pdf?token=%s", orgId, installment.getReceiptId(), limitedScopeToken.getAccessToken());
    // When
    PaaSILChiediStoricoPagamentiRisposta response;
    try (MockedStatic<AuthorizationService> mockedAuth = Mockito.mockStatic(AuthorizationService.class)) {
      mockedAuth.when(() -> AuthorizationService.validateBrokerAdminRole(eq(userInfo)))
        .thenAnswer(inv -> null);

      if (orgIpaCode != null) {
        // Single organization path
        mockedAuth.when(() -> AuthorizationService.getOrganizationIdFromUserInfo(eq(userInfo), eq(orgIpaCode)))
          .thenReturn(orgId);
        mockedAuth.when(() -> AuthorizationService.isOrganizationHandledByBroker(eq(brokerId), eq(userInfo)))
          .thenAnswer(inv -> null);

        when(organizationServiceMock.getOrganizationById(orgId, accessToken))
          .thenReturn(Optional.of(org));
      } else {
        // Broker organizations path
        when(organizationServiceMock.findByBrokerIdAndStatus(brokerId, OrganizationStatus.ACTIVE, accessToken))
          .thenReturn(List.of(org));
      }

      when(debtPositionServiceMock.getDebtPositionsByDebtorFiscalCodeAndDebtorEntityType(
        eq("RSSMRA80A01H501U"), any(PersonEntityType.class), eq(List.of(orgId)), eq(debtPositionTypeOrgCodesToExclude), eq(InstallmentStatus.PAID), any(), eq(accessToken))
      ).thenReturn(List.of(dp));

      when(authnServiceMock.getAccessToken(org.getIpaCode())).thenReturn(orgAccessToken);
      when(receiptServiceMock.getReceiptById(1001L, orgId, accessToken)).thenReturn(marshalledReceipt);
      when(pagatiMapperMock.mapDebtPositionsToEncodedPagatiConRicevuta(installment, org, accessToken))
        .thenReturn(pagatiBytes);
      doReturn(limitedScopeToken).when(authorizationServiceMock).requestLimitedToken(LimitedTokenRequest.builder()
        .organizationId(orgId)
        .app(PU_BFF_APP_NAME)
        .resource(RESOURCE_RECEIPT)
        .resourceId(installment.getReceiptId().toString())
        .expireInSeconds(24L * 60 * 60)
        .singleUsage(false)
        .build(), orgAccessToken);

      response = service.processRequest(request, userInfo, accessToken);
    }

    // Then
    Assertions.assertNotNull(response);
    Assertions.assertEquals(dataTo, response.getDateTo());
    Assertions.assertNotNull(response.getPaaSILStoricoPagamentis());
    Assertions.assertEquals(1, response.getPaaSILStoricoPagamentis().size());

    PaaSILStoricoPagamenti item = response.getPaaSILStoricoPagamentis().getFirst();
    Assertions.assertEquals(org.getIpaCode(), item.getCodIpaEnte());
    Assertions.assertEquals("Comune di Test", item.getDeNomeEnte());
    Assertions.assertEquals(expectedReceiptUrl, item.getUrlDownloadRT());
    DataHandler rtDh = item.getRt();
    DataHandler ctDh = item.getCtPagatiConRicevuta();
    Assertions.assertNotNull(rtDh, "RT DataHandler should be set");
    Assertions.assertNotNull(ctDh, "CtPagatiConRicevuta DataHandler should be set");

    // Verify interactions
    if (orgIpaCode != null) {
      verify(organizationServiceMock).getOrganizationById(orgId, accessToken);
      verify(organizationServiceMock, never()).findByBrokerIdAndStatus(anyLong(), any(OrganizationStatus.class), anyString());
    } else {
      verify(organizationServiceMock, never()).getOrganizationById(anyLong(), anyString());
      verify(organizationServiceMock).findByBrokerIdAndStatus(brokerId, OrganizationStatus.ACTIVE, accessToken);
    }
    verify(debtPositionServiceMock).getDebtPositionsByDebtorFiscalCodeAndDebtorEntityType(
      eq("RSSMRA80A01H501U"), any(PersonEntityType.class), eq(List.of(orgId)), eq(debtPositionTypeOrgCodesToExclude), eq(InstallmentStatus.PAID), any(), eq(accessToken)
    );
  }

  @Test
  void givenInactiveOrganizationWhenProcessRequestThenThrowsInvalidValueException() throws Exception {
    // Given
    String accessToken = "token";
    String orgIpaCode = "IPA123";
    long orgId = 42L;
    Long brokerId = 100L;
    XMLGregorianCalendar dataFrom = toXmlCal(ZonedDateTime.of(2025, 1, 1, 0, 0, 0, 0, ZoneId.systemDefault()));
    CtIdentificativoUnivocoPersonaFG idFG = new CtIdentificativoUnivocoPersonaFG();
    idFG.setCodiceIdentificativoUnivoco("RSSMRA80A01H501U");
    idFG.setTipoIdentificativoUnivoco(StTipoIdentificativoUnivocoPersFG.F);

    PaaSILChiediStoricoPagamenti request = new PaaSILChiediStoricoPagamenti();
    request.setCodIpaEnte(orgIpaCode);
    request.setDataFrom(dataFrom);
    request.setIdentificativoUnivocoPersonaFG(idFG);

    UserInfo userInfo = new UserInfo();
    userInfo.setBrokerId(brokerId);

    when(organizationServiceMock.getOrganizationById(orgId, accessToken))
      .thenReturn(Optional.empty());

    // When - Then
    try (MockedStatic<AuthorizationService> mockedAuth = Mockito.mockStatic(AuthorizationService.class)) {
      mockedAuth.when(() -> AuthorizationService.validateBrokerAdminRole(eq(userInfo)))
        .thenAnswer(inv -> null);
      mockedAuth.when(() -> AuthorizationService.getOrganizationIdFromUserInfo(eq(userInfo), eq(orgIpaCode)))
        .thenReturn(orgId);

      Assertions.assertThrows(InvalidValueException.class, () ->
        service.processRequest(request, userInfo, accessToken)
      );
    }

    verify(organizationServiceMock).getOrganizationById(orgId, accessToken);
    verifyNoInteractions(debtPositionServiceMock, receiptServiceMock, pagatiMapperMock);
  }

  private static XMLGregorianCalendar toXmlCal(ZonedDateTime zdt) throws Exception {
    GregorianCalendar cal = GregorianCalendar.from(zdt);
    return DatatypeFactory.newInstance().newXMLGregorianCalendar(cal);
  }
}
