package it.gov.pagopa.pu.sil.connector.classification.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassificationApisHolderTest extends BaseApiHolderTest {
  @Mock
  private RestTemplateBuilder restTemplateBuilderMock;

  private ClassificationApisHolder apisHolder;
  private ClassificationApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = ClassificationApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new ClassificationApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getAssessmentsBalanceViewSearchControllerApi(null));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getAssessmentsBalanceViewSearchControllerApi(accessToken)
        .crudAssessmentsBalanceViewFindClosedByOrganizationIdAndIuf(1L, "IUF1"),
      new ParameterizedTypeReference<>() {
      });
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getAssessmentsBalanceViewSearchControllerApi(accessToken)
        .crudAssessmentsBalanceViewFindClosedByOrganizationIdAndIuf(1L, "IUF1"),
      new ParameterizedTypeReference<>() {
      }
    );
  }

  @Test
  void whenGetAssessmentsBalanceViewSearchControllerApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getAssessmentsBalanceViewSearchControllerApi(accessToken)
        .crudAssessmentsBalanceViewFindClosedByOrganizationIdAndIuf(1L, "IUF1"),
      apisHolder::unload);
  }
}
