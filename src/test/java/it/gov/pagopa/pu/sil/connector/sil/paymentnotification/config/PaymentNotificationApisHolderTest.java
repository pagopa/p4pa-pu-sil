package it.gov.pagopa.pu.sil.connector.sil.paymentnotification.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.sil.BaseAgidIntegrityBasedApiHolderTest;
import it.gov.pagopa.sil.paymentnotification.dto.generated.PaymentDataDTO;
import it.gov.pagopa.sil.paymentnotification.dto.generated.PaymentNotificationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentNotificationApisHolderTest extends BaseAgidIntegrityBasedApiHolderTest {

  private PaymentNotificationApisHolder apisHolder;
  private PaymentNotificationApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = PaymentNotificationApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();

    apisHolder = new PaymentNotificationApisHolder(apiClientConfig, puIntegrityDataConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getPaymentNotificationNativeApi("accessToken", "http://example.com"));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> {
        apisHolder.getPaymentNotificationNativeApi(accessToken, "http://example.com")
          .paymentNotification(new PaymentNotificationRequest("RT123", new PaymentDataDTO()));
        return null;
      }
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> {
      apisHolder.getPaymentNotificationNativeApi(accessToken, "http://example.com")
        .paymentNotification(new PaymentNotificationRequest("RT123", new PaymentDataDTO()));
      return null;
    });
  }

  @Test
  void whenGetPaymentNotificationNativeApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> {
        apisHolder.getPaymentNotificationNativeApi(accessToken, "http://example.com")
          .paymentNotification(new PaymentNotificationRequest("RT123", new PaymentDataDTO()));
        return null;
      },
      apisHolder::unload);
  }
}
