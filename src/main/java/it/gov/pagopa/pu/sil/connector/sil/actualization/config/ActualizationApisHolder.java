package it.gov.pagopa.pu.sil.connector.sil.actualization.config;

import it.gov.pagopa.pu.sil.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.sil.config.rest.agid.AgidDataIntegrityInterceptor;
import it.gov.pagopa.pu.sil.config.rest.agid.PuIntegrityDataConfig;
import it.gov.pagopa.sil.actualization.client.generated.DefaultApi;
import it.gov.pagopa.sil.actualization.dto.generated.Error;
import it.gov.pagopa.sil.actualization.generated.ApiClient;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ActualizationApisHolder {
  private final RestClient restClient;
  private final Map<String, DefaultApi> actualizationApisMap = new ConcurrentHashMap<>();
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public ActualizationApisHolder(
    ActualizationApiClientConfig clientConfig,
    PuIntegrityDataConfig puIntegrityDataConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    restClientBuilder.requestInterceptors(interceptors -> interceptors.add(new AgidDataIntegrityInterceptor(puIntegrityDataConfig)));

    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "SIL-ACTUALIZATION",
      Error.class, Error::getCode, Error::getMessage)
    );
  }

  @PreDestroy
  public void unload(){
    bearerTokenHolder.remove();
  }

  public DefaultApi getActualizationNativeApi(String accessToken, String serviceUrl) {
    bearerTokenHolder.set(accessToken);
    return actualizationApisMap.computeIfAbsent(serviceUrl, url -> {
      ApiClient apiClient = new ApiClient(restClient);
      apiClient.setBasePath(serviceUrl);
      apiClient.setBearerToken(bearerTokenHolder::get);
      return new DefaultApi(apiClient);
    });
  }
}
