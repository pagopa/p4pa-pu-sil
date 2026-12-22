package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.sil.BaseAgidIntegrityBasedApiHolderTest;
import it.gov.pagopa.sil.actualization.dto.generated.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActualizationApisHolderTest extends BaseAgidIntegrityBasedApiHolderTest {

  private ActualizationApisHolder apisHolder;
  private ActualizationApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = ActualizationApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();

    apisHolder = new ActualizationApisHolder(apiClientConfig, puIntegrityDataConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getActualizationNativeApi(null, "http://serviceexample.com"));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getActualizationNativeApi(accessToken, "http://example.com")
        .actualization(new Payment())
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getActualizationNativeApi(accessToken, "http://example.com")
        .actualization(new Payment())
    );
  }

  @Test
  void whenGetInstallmentApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getActualizationNativeApi(accessToken, "http://example.com")
        .actualization(new Payment()),
      apisHolder::unload);
  }
}
