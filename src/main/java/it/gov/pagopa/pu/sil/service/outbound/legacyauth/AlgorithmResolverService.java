package it.gov.pagopa.pu.sil.service.outbound.legacyauth;

import com.auth0.jwt.algorithms.Algorithm;
import it.gov.pagopa.pu.organization.dto.generated.JwtAlgorithm;
import it.gov.pagopa.pu.sil.utils.CertUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class AlgorithmResolverService {
  private static final String RSA = "RSA";
  private static final String ECDSA = "EC";

  private final ConcurrentMap<Pair<JwtAlgorithm, String>, Algorithm> algorithmCache = new ConcurrentHashMap<>();

  public Algorithm resolveAlgorithm(JwtAlgorithm algorithm, String privateKey) {
    if (algorithm == null) {
      throw new IllegalArgumentException("Algorithm must not be null");
    }
    return algorithmCache.compute(Pair.of(algorithm, privateKey), (k, v) -> {
      try {
        byte[] privateKeyDecoded = Base64.getDecoder().decode(privateKey);
        return switch (algorithm) {
          case JwtAlgorithm.HS256 -> Algorithm.HMAC256(privateKeyDecoded);
          case JwtAlgorithm.HS384 -> Algorithm.HMAC384(privateKeyDecoded);
          case JwtAlgorithm.HS512 -> Algorithm.HMAC512(privateKeyDecoded);
          case JwtAlgorithm.RS256 -> Algorithm.RSA256(null, (RSAPrivateKey) CertUtils.pemKey2PrivateKey(RSA, privateKey));
          case JwtAlgorithm.RS384 -> Algorithm.RSA384(null, (RSAPrivateKey) CertUtils.pemKey2PrivateKey(RSA, privateKey));
          case JwtAlgorithm.RS512 -> Algorithm.RSA512(null, (RSAPrivateKey) CertUtils.pemKey2PrivateKey(RSA, privateKey));
          case JwtAlgorithm.ES256 -> Algorithm.ECDSA256(null, (ECPrivateKey) CertUtils.pemKey2PrivateKey(ECDSA, privateKey));
          case JwtAlgorithm.ES384 -> Algorithm.ECDSA384(null, (ECPrivateKey) CertUtils.pemKey2PrivateKey(ECDSA, privateKey));
          case JwtAlgorithm.ES512 -> Algorithm.ECDSA512(null, (ECPrivateKey) CertUtils.pemKey2PrivateKey(ECDSA, privateKey));
        };
      } catch (InvalidKeySpecException | NoSuchAlgorithmException | IOException e) {
        throw new IllegalStateException("Cannot load private key", e);
      }
    });
  }
}
