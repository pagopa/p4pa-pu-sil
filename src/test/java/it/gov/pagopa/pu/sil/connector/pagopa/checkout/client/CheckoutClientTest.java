package it.gov.pagopa.pu.sil.connector.pagopa.checkout.client;

import it.gov.pagopa.nodo.checkout.dto.generated.CartRequest;
import it.gov.pagopa.nodo.checkout.generated.ApiClient;
import it.gov.pagopa.pu.sil.connector.pagopa.checkout.config.CheckoutApiClientConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.URI;
import java.util.Objects;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

@ExtendWith(MockitoExtension.class)
class CheckoutClientTest {

  protected final RestClient.Builder restClientBuilder = RestClient.builder();
  protected final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();
  private final ClientHttpRequestFactory mockRequestFactory = (ClientHttpRequestFactory)Objects.requireNonNull(ReflectionTestUtils.getField(restClientBuilder, "requestFactory"));

  @AfterEach
  void clear() {
    server.verify();
    server.reset();
  }

  private CheckoutClient checkoutClient;
  private CheckoutApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = CheckoutApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();


    checkoutClient = new CheckoutClient(apiClientConfig, restClientBuilder);

    // Restore clientRequestFactory to the mock one, as the CheckoutClient constructor overrides it with a custom one.
    ApiClient apiClient = checkoutClient.getCheckoutApiClient().getApiClient();
    RestClient restClient = apiClient.getRestClient();
    ReflectionTestUtils.setField(restClient, "clientRequestFactory", mockRequestFactory);
  }

  @Test
  void givenValidRequestWhenCheckoutCartThenOk(){
    //given
    String expectedResponse = "http://location";
    CartRequest request = new CartRequest();

    server.expect(ExpectedCount.once(), requestTo(new DefaultUriBuilderFactory(apiClientConfig.getBaseUrl()).builder().path("/carts").build()))
      .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
      .andRespond(MockRestResponseCreators.withStatus(CheckoutClient.FAKE_REDIRECT_STATUS)
        .location(URI.create(expectedResponse))
      );

    //when
    String response = checkoutClient.checkoutCart(request);

    //verify
    Assertions.assertSame(expectedResponse, response);
  }

  @Test
  void givenRedirectUrlNullWhenCheckoutCartThenException(){
    //given
    CartRequest request = new CartRequest();

    server.expect(ExpectedCount.once(), requestTo(new DefaultUriBuilderFactory(apiClientConfig.getBaseUrl()).builder().path("/carts").build()))
      .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
      .andRespond(MockRestResponseCreators.withStatus(CheckoutClient.FAKE_REDIRECT_STATUS));

    //when
    String response = checkoutClient.checkoutCart(request);

    //verify
    Assertions.assertNull(response);
  }

  @Test
  void givenNoRedirectionWhenCheckoutCartThenException(){
    //given
    CartRequest request = new CartRequest();

    server.expect(ExpectedCount.once(), requestTo(new DefaultUriBuilderFactory(apiClientConfig.getBaseUrl()).builder().path("/carts").build()))
      .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
      .andRespond(MockRestResponseCreators.withStatus(HttpStatus.OK));

    //when
    String response = checkoutClient.checkoutCart(request);

    //verify
    Assertions.assertNull(response);
  }

  @Test
  void returnsModifiedResponseFor3xxStatus() {
    //given
    String expectedResponse = "http://location";
    CartRequest request = new CartRequest();

    server.expect(ExpectedCount.once(), requestTo(new DefaultUriBuilderFactory(apiClientConfig.getBaseUrl()).builder().path("/carts").build()))
      .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
      .andRespond(MockRestResponseCreators.withStatus(HttpStatus.FOUND)
        .location(URI.create(expectedResponse))
      );

    //when
    String response = checkoutClient.checkoutCart(request);

    //verify
    Assertions.assertSame(expectedResponse, response);
  }

}
