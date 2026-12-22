package it.gov.pagopa.pu.sil.connector.sil.paymentnotification.config;

import it.gov.pagopa.pu.sil.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.sil.config.rest.agid.AgidDataIntegrityInterceptor;
import it.gov.pagopa.pu.sil.config.rest.agid.PuIntegrityDataConfig;
import it.gov.pagopa.sil.paymentnotification.client.generated.DefaultApi;
import it.gov.pagopa.sil.paymentnotification.dto.generated.Error;
import it.gov.pagopa.sil.paymentnotification.generated.ApiClient;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentNotificationApisHolder {
  private final RestClient restClient;
  private final Map<String, DefaultApi> paymentNotificationApisMap = new ConcurrentHashMap<>();
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public PaymentNotificationApisHolder(
    PaymentNotificationApiClientConfig clientConfig,
    PuIntegrityDataConfig puIntegrityDataConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    restClientBuilder.requestInterceptors(interceptors -> interceptors.add(new AgidDataIntegrityInterceptor(puIntegrityDataConfig)));
    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "SIL-PAYMENT-NOTIFICATION",
      Error.class, Error::getFaultCode, Error::getFaultDescription)
    );
  }

  @PreDestroy
  public void unload(){
    bearerTokenHolder.remove();
  }

  public DefaultApi getPaymentNotificationNativeApi(String accessToken, String serviceUrl) {
    bearerTokenHolder.set(accessToken);
    return paymentNotificationApisMap.computeIfAbsent(serviceUrl, url -> {
      ApiClient apiClient = new ApiClient(restClient);
      apiClient.setBasePath(serviceUrl);
      apiClient.setBearerToken(bearerTokenHolder::get);
      return new DefaultApi(apiClient);
    });
  }
}
