package it.gov.pagopa.pu.sil.connector.pagopapayments.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PagoPaPaymentsApisHolderTest extends BaseApiHolderTest {

  private PagoPaPaymentsApisHolder apisHolder;
  private PagoPaPaymentsApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = PagoPaPaymentsApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new PagoPaPaymentsApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getPrintPaymentNoticeApi(null));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken ->
        apisHolder.getPrintPaymentNoticeApi(accessToken)
          .getSignedUrl(1L, "folderId")
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken ->
      apisHolder.getPrintPaymentNoticeApi(accessToken)
        .getSignedUrl(1L, "folderId")
    );
  }

  @Test
  void whenGetSignedUrlApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken ->
        apisHolder.getPrintPaymentNoticeApi(accessToken)
          .getSignedUrl(1L, "folderId"),
      apisHolder::unload);
  }
}
