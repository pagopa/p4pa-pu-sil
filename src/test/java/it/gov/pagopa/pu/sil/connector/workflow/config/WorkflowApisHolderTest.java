package it.gov.pagopa.pu.sil.connector.workflow.config;

import it.gov.pagopa.pu.sil.config.json.JsonConfig;
import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowApisHolderTest extends BaseApiHolderTest {
  @Mock
  private RestTemplateBuilder restTemplateBuilderMock;

  private WorkflowApisHolder apisHolder;
  private WorkflowApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = WorkflowApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new WorkflowApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getWorkflowApi(null));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getWorkflowApi(accessToken)
        .waitWorkflowCompletion("1234", 1, 1000),
      new ParameterizedTypeReference<>() {
      });
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getWorkflowApi(accessToken)
        .waitWorkflowCompletion("1234", 1, 1000),
      new ParameterizedTypeReference<>() {
      }
    );
  }

  @Test
  void whenDebtPositionApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      accessToken -> apisHolder.getWorkflowApi(accessToken)
        .waitWorkflowCompletion("1234", 1, 1000),
      apisHolder::unload);
  }

}
