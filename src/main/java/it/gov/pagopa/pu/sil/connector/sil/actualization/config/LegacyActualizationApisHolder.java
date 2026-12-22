package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.pu.sil.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.sil.actualizationlegacy.client.generated.DefaultApi;
import it.gov.pagopa.sil.actualizationlegacy.generated.ApiClient;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LegacyActualizationApisHolder {
  private final RestClient restClient;
  private final Map<String, DefaultApi> actualizationApisMap = new ConcurrentHashMap<>();
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public LegacyActualizationApisHolder(ActualizationApiClientConfig clientConfig,
                                       RestClient.Builder restClientBuilder) {
    this.restClient = clientConfig.buildRestClient(restClientBuilder, HttpClientErrorJsonBodyHandler.statusOnly("SIL-ACTUALIZATION-LEGACY"));
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public DefaultApi getAmountUpdatesLegacyApi(String accessToken, String serviceUrl) {
    bearerTokenHolder.set(accessToken);
    return actualizationApisMap.computeIfAbsent(serviceUrl, url -> {
      ApiClient apiClient = new ApiClient(restClient);
      apiClient.setBasePath(serviceUrl);
      apiClient.setBearerToken(bearerTokenHolder::get);
      return new DefaultApi(apiClient);
    });
  }
}
