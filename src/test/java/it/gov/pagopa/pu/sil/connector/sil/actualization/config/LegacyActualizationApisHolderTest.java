package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import it.gov.pagopa.sil.actualizationlegacy.dto.generated.Credentials;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.util.DefaultUriBuilderFactory;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegacyActualizationApisHolderTest extends BaseApiHolderTest {
  @Mock
  private RestTemplateBuilder restTemplateBuilderMock;

  private LegacyActualizationApisHolder apisHolder;

  @BeforeEach
  void setUp() {    ActualizationApiClientConfig clientConfig = new ActualizationApiClientConfig();
    apisHolder = new LegacyActualizationApisHolder(clientConfig, restClientBuilder);
  }

  @Test
  void whenGetInstallmentApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getAmountUpdatesLegacyApi(accessToken, "http://example.com")
        .login(new Credentials()),
      apisHolder::unload,
      AUTH_TYPE.NO_AUTH);
  }
}
