package it.gov.pagopa.pu.sil.connector.sil;

import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.util.DateUtils;
import it.gov.pagopa.pu.sil.config.rest.agid.PuIntegrityDataConfig;
import it.gov.pagopa.pu.sil.connector.BaseApiHolderTest;
import it.gov.pagopa.pu.sil.utils.AgidUtils;
import it.gov.pagopa.pu.sil.utils.CertUtils;
import it.gov.pagopa.pu.sil.utils.CertUtilsTest;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public abstract class BaseAgidIntegrityBasedApiHolderTest extends BaseApiHolderTest {

  protected final PuIntegrityDataConfig puIntegrityDataConfig = PuIntegrityDataConfig.builder()
    .privateKey(CertUtilsTest.PRIVATE_KEY)
    .publicKey(CertUtilsTest.PUBLIC_KEY)
    .expirationMinutes(10L)
    .build();
  protected final RSASSASigner jwsRsaSigner;

  {
    try {
      jwsRsaSigner = new RSASSASigner(
        CertUtils.pemKey2PrivateKey("RSA", puIntegrityDataConfig.getPrivateKey())
      );
    } catch (InvalidKeySpecException | NoSuchAlgorithmException |
             IOException e) {
      throw new RuntimeException(e);
    }
  }

  @Override
  protected void verifyApplicationNameConfiguration(Object api) {
    expectedRequestInterceptorCounts = 2; // AgidIntegrityBasedApiHolder adds additional interceptor for authentication
    super.verifyApplicationNameConfiguration(api);
  }

  @Override
  protected void configureServerExpectations(AUTH_TYPE authType, String authHeader, List<String> accessTokens) {
    accessTokens.forEach(accessToken ->
      server.expect(ExpectedCount.once(), MockRestRequestMatchers.anything())
        .andExpect(MockRestRequestMatchers.header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
        .andExpect(MockRestRequestMatchers.header(HttpHeaders.CONTENT_ENCODING, "UTF-8"))
        .andExpect(MockRestRequestMatchers.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
        .andExpect(request -> {
          byte[] body = ((MockClientHttpRequest) request).getBodyAsBytes();
          String digest = AgidUtils.buildDigest(new String(body));

          MockRestRequestMatchers.header("Digest", digest).match(request);

          String actualSignature = request.getHeaders().getFirst("Agid-JWT-Signature");
          Assertions.assertNotNull(actualSignature, "Agid-JWT-Signature header should not be null");

          String expectedSignature = getExpectedAgidJWTSignature(actualSignature, digest, jwsRsaSigner);
          MockRestRequestMatchers.header("Agid-JWT-Signature", expectedSignature).match(request);
        })
        .andRespond(MockRestResponseCreators.withNoContent()));
  }

  @SneakyThrows
  private String getExpectedAgidJWTSignature(String actualSignature, String digest, RSASSASigner jwsRsaSigner) {
    SignedJWT actualSignedJWT = SignedJWT.parse(actualSignature);
    JWTClaimsSet actualClaims = actualSignedJWT.getJWTClaimsSet();

    Map<String, Object> expectedSignatureClaims = new HashMap<>(SignedJWT.parse(AgidUtils.buildAgidJwtSignature(
      digest,
      puIntegrityDataConfig,
      jwsRsaSigner
    )).getJWTClaimsSet().getClaims());
    expectedSignatureClaims.put("jti", actualClaims.getJWTID());
    expectedSignatureClaims.put("iat", DateUtils.toSecondsSinceEpoch(actualClaims.getIssueTime()));
    expectedSignatureClaims.put("exp", DateUtils.toSecondsSinceEpoch(actualClaims.getExpirationTime()));

    return AgidUtils.signJwtRSA(
      JWTClaimsSet.parse(expectedSignatureClaims),
      UUID.nameUUIDFromBytes(puIntegrityDataConfig.getPublicKey().getBytes(StandardCharsets.UTF_8)).toString(),
      jwsRsaSigner).serialize();
  }
}
