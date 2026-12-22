package it.gov.pagopa.pu.sil.connector.sil.paymentnotification.client;

import it.gov.pagopa.pu.auth.dto.generated.UserInfo;
import it.gov.pagopa.pu.organization.dto.generated.OrgSilServiceDTO;
import it.gov.pagopa.pu.sil.connector.sil.paymentnotification.config.LegacyPaymentNotificationApisHolder;
import it.gov.pagopa.pu.sil.registry.RegistryContextData;
import it.gov.pagopa.pu.sil.registry.RegistryEventType;
import it.gov.pagopa.pu.sil.registry.RegistryLogger;
import it.gov.pagopa.pu.sil.registry.RegistryLoggerTest;
import it.gov.pagopa.pu.sil.utils.Utilities;
import it.gov.pagopa.sil.paymentnotificationlegacy.client.generated.DefaultApi;
import it.gov.pagopa.sil.paymentnotificationlegacy.dto.generated.PaymentNotification;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegacyPaymentNotificationClientTest {
  @Mock
  private LegacyPaymentNotificationApisHolder legacyPaymentNotificationApisHolderMock;
  @Mock
  private DefaultApi paymentNotificationLegacyApiClientMock;
  @Mock
  private RegistryLogger registryLoggerMock;

  private LegacyPaymentNotificationClient client;

  private static final String AUX_DIGIT = "3";

  @BeforeEach
  void setUp() {
    client = new LegacyPaymentNotificationClient(legacyPaymentNotificationApisHolderMock, registryLoggerMock, AUX_DIGIT);
  }

  @AfterEach
  void tearDown() {
    Mockito.verifyNoMoreInteractions(legacyPaymentNotificationApisHolderMock,
                                      paymentNotificationLegacyApiClientMock,
                                      registryLoggerMock);
  }

  @Test
  void whenNotifyPaymentThenInvokeClient() {
    // Given
    String serviceUrl = "http://example.com/";
    String accessToken = "accessToken";
    String orgFiscalCode = "orgFiscalCode";
    OrgSilServiceDTO orgSilServiceDTO = new OrgSilServiceDTO()
      .orgSilServiceId(1L)
      .applicationName("TestApp")
      .serviceUrl(serviceUrl)
      .flagLegacy(true);
    String nav = "31234567890";
    UserInfo loggedUser = mock(UserInfo.class);
    PaymentNotification paymentNotification = new PaymentNotification()
      .rt("RT123")
      .esito("OK");

    RegistryContextData expectedContextData = RegistryContextData.builder()
      .orgFiscalCode(orgFiscalCode)
      .eventType(RegistryEventType.SIL_notificaPagamento)
      .orgSilServiceName("TestApp")
      .iuv(Utilities.nav2Iuv(nav, AUX_DIGIT))
      .loggedUser(loggedUser)
      .build();
    RegistryLoggerTest.configureRegistryLoggerMock(registryLoggerMock, expectedContextData, paymentNotification, false, false);

    when(legacyPaymentNotificationApisHolderMock.getPaymentNotificationLegacyApi(accessToken, serviceUrl))
      .thenReturn(paymentNotificationLegacyApiClientMock);
    Mockito.doNothing().when(paymentNotificationLegacyApiClientMock)
      .paymentNotification(paymentNotification);

    // When Then
    assertDoesNotThrow(() -> client.notifyPayment(orgFiscalCode, orgSilServiceDTO, nav, loggedUser, accessToken, paymentNotification));
  }
}
