package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.sil.actualizationlegacy.generated.ApiClient;
import it.gov.pagopa.sil.actualizationlegacy.client.generated.DefaultApi;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LegacyActualizationApisHolder {
  private final ActualizationApiClientConfig clientConfig;
  private final RestTemplate restTemplate;
  private final Map<String, DefaultApi> actualizationApisMap = new ConcurrentHashMap<>();
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public LegacyActualizationApisHolder(ActualizationApiClientConfig clientConfig,
                                       RestClient.Builder restClientBuilder) {
    this.restTemplate = restTemplateBuilder.build();
    this.clientConfig = clientConfig;

    if (clientConfig.isPrintBodyWhenError()) {
      restTemplate.setErrorHandler(RestTemplateConfig.bodyPrinterWhenError("SIL-ACTUALIZATION-LEGACY"));
    }
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public DefaultApi getAmountUpdatesLegacyApi(String accessToken, String serviceUrl) {
    bearerTokenHolder.set(accessToken);
    return actualizationApisMap.computeIfAbsent(serviceUrl, url -> {
      ApiClient apiClient = new ApiClient(restTemplate);
      apiClient.setBasePath(serviceUrl);
      apiClient.setBearerToken(bearerTokenHolder::get);
      apiClient.setMaxAttemptsForRetry(Math.max(1, clientConfig.getMaxAttempts()));
      apiClient.setWaitTimeMillis(clientConfig.getWaitTimeMillis());
      return new DefaultApi(apiClient);
    });
  }
}
