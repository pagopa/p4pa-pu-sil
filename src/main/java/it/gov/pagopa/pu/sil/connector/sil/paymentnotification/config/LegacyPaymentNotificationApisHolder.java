package it.gov.pagopa.pu.sil.connector.sil.paymentnotification.config;

import it.gov.pagopa.pu.sil.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.sil.paymentnotificationlegacy.client.generated.DefaultApi;
import it.gov.pagopa.sil.paymentnotificationlegacy.dto.generated.PaymentNotificationError;
import it.gov.pagopa.sil.paymentnotificationlegacy.generated.ApiClient;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LegacyPaymentNotificationApisHolder {
  private final RestClient restClient;
  private final Map<String, DefaultApi> legacyPaymentNotificationApisMap = new ConcurrentHashMap<>();
  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public LegacyPaymentNotificationApisHolder(
    PaymentNotificationApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper) {
    this.restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "SIL-PAYMENT-NOTIFICATION-LEGACY",
      PaymentNotificationError.class, (PaymentNotificationError t) -> t.getCode().getValue(), PaymentNotificationError::getMessage));
  }

  @PreDestroy
  public void unload(){
    bearerTokenHolder.remove();
  }

  public DefaultApi getPaymentNotificationLegacyApi(String accessToken, String serviceUrl) {
    bearerTokenHolder.set(accessToken);
    return legacyPaymentNotificationApisMap.computeIfAbsent(serviceUrl, url -> {
      ApiClient apiClient = new ApiClient(restClient);
      apiClient.setBasePath(serviceUrl);
      apiClient.setBearerToken(bearerTokenHolder::get);
      return new DefaultApi(apiClient);
    });
  }
}
