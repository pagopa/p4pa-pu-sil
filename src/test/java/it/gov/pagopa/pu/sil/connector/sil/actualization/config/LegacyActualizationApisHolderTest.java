package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import it.gov.pagopa.sil.actualizationlegacy.dto.generated.Credentials;
import it.gov.pagopa.sil.actualizationlegacy.dto.generated.Pagamento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LegacyActualizationApisHolderTest extends BaseApiHolderTest {

  private LegacyActualizationApisHolder apisHolder;
  private ActualizationApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = ActualizationApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();

    apisHolder = new LegacyActualizationApisHolder(apiClientConfig, restClientBuilder);

    verifyApplicationNameConfiguration(apisHolder.getAmountUpdatesLegacyApi(null, "http://serviceexample.com"));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getAmountUpdatesLegacyApi(accessToken, "http://example.com")
        .login(new Credentials())
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getAmountUpdatesLegacyApi(accessToken, "http://example.com")
      .login(new Credentials())
    );
  }

  @Test
  void whenGetInstallmentApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getAmountUpdatesLegacyApi(accessToken, "http://example.com")
        .attualizzazione(new Pagamento()),
      apisHolder::unload);
  }
}
