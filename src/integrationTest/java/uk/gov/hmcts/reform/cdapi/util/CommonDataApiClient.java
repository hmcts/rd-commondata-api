package uk.gov.hmcts.reform.cdapi.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.cdapi.config.JacksonConfiguration;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static uk.gov.hmcts.reform.cdapi.util.JwtTokenUtil.generateAuthToken;
import static uk.gov.hmcts.reform.cdapi.util.JwtTokenUtil.generateS2SToken;

@Slf4j
@PropertySource(value = "/integrationTest/resources/application-test.yml")
public class CommonDataApiClient {

    private static final String APP_BASE_PATH = "/refdata/commondata";

    private static String JWT_TOKEN = null;
    private final Integer commonDataApiPort;
    private final JsonMapper objectMapper = JacksonConfiguration.configure(JsonMapper.builder()).build();
    private final RestTemplate restTemplate = new RestTemplate();

    private String baseUrl;

    private String issuer;
    private long expiration;

    @Value("${s2s-authorised.services}")
    private String serviceName;

    public CommonDataApiClient(int port, String issuer, Long tokenExpirationInterval) {
        this.commonDataApiPort = port;
        this.baseUrl = "http://localhost:" + commonDataApiPort + APP_BASE_PATH;
        this.issuer = issuer;
        this.expiration = tokenExpirationInterval;
    }

    public Object retrieveCaseFlagsByServiceId(String queryParam,
                                               Class<?> clazz,
                                               String path) {
        ResponseEntity<Object> responseEntity = getRequest(APP_BASE_PATH + path + queryParam, clazz, "");
        return mapCaseFlagsByServiceIdResponse(responseEntity, clazz);
    }

    public Object retrieveCategoriesWithOutExternalReference(String queryParam,
                                               Class<?> clazz,
                                               String path) {
        ResponseEntity<Object> responseEntity = getRequest(APP_BASE_PATH + path + queryParam, clazz, "");
        return mapCaseFlagsByServiceId(responseEntity, clazz);
    }

    public Object retrieveCaseFlagsByServiceIdJsonFormat(String queryParam, Class<?> clazz,
                                                         String path) {
        ResponseEntity<Object> responseEntity = getRequest(APP_BASE_PATH + path + queryParam, String.class, "");
        return responseEntity.getBody();
    }

    private Object mapCaseFlagsByServiceIdResponse(ResponseEntity<Object> responseEntity,
                                                   Class<?> clazz) {
        HttpStatusCode status = responseEntity.getStatusCode();

        if (status.is2xxSuccessful()) {
            return objectMapper.readValue(String.valueOf(responseEntity.getBody()), clazz);
        } else {
            Map<String, Object> errorResponseMap = new HashMap<>();
            errorResponseMap.put(
                "response_body",
                objectMapper.readValue(String.valueOf(responseEntity.getBody()), clazz)
            );
            errorResponseMap.put("http_status", status);
            return errorResponseMap;
        }

    }

    //to Test Json include only not empty values property
    private Object mapCaseFlagsByServiceId(ResponseEntity<Object> responseEntity,
                                                   Class<?> clazz) {
        HttpStatusCode status = responseEntity.getStatusCode();

        if (status.is2xxSuccessful()) {
            Object parsed = objectMapper.readValue(String.valueOf(responseEntity.getBody()), Object.class);
            JsonMapper nonEmptyMapper = JacksonConfiguration.configure(JsonMapper.builder())
                .changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(JsonInclude.Include.NON_EMPTY))
                .build();
            return nonEmptyMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(parsed);
        } else {
            Map<String, Object> errorResponseMap = new HashMap<>();
            errorResponseMap.put(
                "response_body",
                objectMapper.readValue(String.valueOf(responseEntity.getBody()), clazz)
            );
            errorResponseMap.put("http_status", status);
            return errorResponseMap;
        }

    }

    private ResponseEntity<Object> getRequest(String uriPath, Class<?> clasz, Object... params) {

        try {
            HttpEntity<?> request = new HttpEntity<>(getMultipleAuthHeaders());
            String url = "http://localhost:" + commonDataApiPort + uriPath;
            // Always fetch the raw JSON body so Jackson 3 owns deserialization (same customizer as MVC).
            ResponseEntity<String> responseEntity = restTemplate.exchange(
                    url,
                HttpMethod.GET,
                request,
                String.class,
                params
            );
            return ResponseEntity.status(responseEntity.getStatusCode()).body(responseEntity.getBody());
        } catch (HttpStatusCodeException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(ex.getResponseBodyAsString());
        }
    }

    private HttpHeaders getMultipleAuthHeaders() {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.ALL));
        if (StringUtils.isBlank(JWT_TOKEN)) {

            JWT_TOKEN = generateS2SToken(serviceName);
        }
        headers.add("ServiceAuthorization", JWT_TOKEN);
        String bearerToken = "Bearer ".concat(getBearerToken(UUID.randomUUID().toString()));
        headers.add("Authorization", bearerToken);

        return headers;
    }

    private String getBearerToken(String userId) {

        return generateAuthToken(issuer, false, userId, null);

    }

}
