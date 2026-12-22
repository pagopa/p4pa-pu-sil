package it.gov.pagopa.pu.sil.connector.auth.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthApiHolderTest extends BaseApiHolderTest {

  private AuthApisHolder apisHolder;
  private AuthApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = AuthApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new AuthApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getAuthnApi(null));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      apiKey -> apisHolder.getAuthnApi(apiKey)
        .getUserInfo());
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(apiKey -> apisHolder.getAuthnApi(apiKey)
        .getUserInfo()
    );
  }

  @Test
  void whenGetAuthnApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getAuthnApi(accessToken)
        .getUserInfo(),
      apisHolder::unload);
  }

}
