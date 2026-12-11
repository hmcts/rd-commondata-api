package uk.gov.hmcts.reform.cdapi.oidc;

import com.nimbusds.oauth2.sdk.util.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.reform.cdapi.repository.IdamRepository;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames.ACCESS_TOKEN;

/**
 * Parses the JWT access token and loads IDAM roles as Spring authorities.
 * Controllers only require an authenticated principal; roles are enrichment.
 * IDAM userinfo failures must not fail the request after the JWT has already
 * been signature/issuer validated — otherwise Boot 4 Feign/IdAM client faults
 * surface as HTTP 403 via {@code SecurityEndpointFilter}.
 */
@Component
@Slf4j
public class JwtGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    public static final String TOKEN_NAME = "tokenName";

    private final IdamRepository idamRepository;

    @Autowired
    public JwtGrantedAuthoritiesConverter(IdamRepository idamRepository) {
        this.idamRepository = idamRepository;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {

        List<GrantedAuthority> authorities = new ArrayList<>();
        if (Boolean.TRUE.equals(jwt.hasClaim(TOKEN_NAME)) && jwt.getClaim(TOKEN_NAME).equals(ACCESS_TOKEN)) {
            try {
                UserInfo userInfo = idamRepository.getUserInfo(jwt.getTokenValue());
                if (userInfo != null && !CollectionUtils.isEmpty(userInfo.getRoles())) {
                    authorities = extractAuthorityFromClaims(userInfo.getRoles());
                }
            } catch (RuntimeException ex) {
                log.error("Failed to enrich authorities from IDAM userinfo; "
                    + "continuing with authenticated JWT only", ex);
            }
        }
        return authorities;
    }

    private List<GrantedAuthority> extractAuthorityFromClaims(List<String> roles) {
        return roles.stream()
            .map(SimpleGrantedAuthority::new)
            .map(GrantedAuthority.class::cast)
            .toList();
    }
}
