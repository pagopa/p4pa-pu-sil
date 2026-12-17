package it.gov.pagopa.pu.sil.service.outbound;

import it.gov.pagopa.pu.auth.dto.generated.AccessToken;
import it.gov.pagopa.pu.auth.dto.generated.UserInfo;
import it.gov.pagopa.pu.organization.dto.generated.OrgSilServiceDTO;
import it.gov.pagopa.pu.sil.service.outbound.legacyauth.SilLegacyAuthFacadeService;
import it.gov.pagopa.pu.sil.utils.Constants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SilAccessTokenService {
  private final SilLegacyAuthFacadeService silLegacyAuthFacadeService;

  private final Map<Long, Pair<LocalDateTime, String>> orgSilServiceId2legacyAccessTokensMap = new ConcurrentHashMap<>();

  public SilAccessTokenService(SilLegacyAuthFacadeService silLegacyAuthFacadeService) {
      this.silLegacyAuthFacadeService = silLegacyAuthFacadeService;
  }

  public String getSilAccessToken(String orgFiscalCode, String nav, UserInfo loggedUser, OrgSilServiceDTO orgSilService, String loggedUserAccessToken) {
    if (!orgSilService.getFlagLegacy()) {
      log.debug("Using current access token for orgSilServiceId: {}", orgSilService.getOrgSilServiceId());
      return loggedUserAccessToken;
    }
    return orgSilServiceId2legacyAccessTokensMap.compute(orgSilService.getOrgSilServiceId(), (k, v) -> {
      if (v == null || LocalDateTime.now(Constants.ZONEID).isAfter(v.getLeft())) {
        log.info("retrieve {} authentication  for orgSilServiceId: {}",
          orgSilService.getAuthConfig() != null ? orgSilService.getAuthConfig().getClass().getSimpleName() : "null",
          orgSilService.getOrgSilServiceId());
        LocalDateTime tokenRequestDateTime = LocalDateTime.now(Constants.ZONEID);
        AccessToken accessToken = silLegacyAuthFacadeService.authenticate(orgFiscalCode, nav, loggedUser, orgSilService);
        LocalDateTime expiration = tokenRequestDateTime.plusSeconds(accessToken.getExpiresIn() - 5L);
        return Pair.of(expiration, accessToken.getAccessToken());
      } else {
        return v;
      }
    }).getRight();
  }
}
