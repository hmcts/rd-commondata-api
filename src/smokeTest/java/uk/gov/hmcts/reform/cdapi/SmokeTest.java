package uk.gov.hmcts.reform.cdapi;

import io.restassured.response.Response;
import lombok.extern.slf4j.Slf4j;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import net.serenitybdd.rest.SerenityRest;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@WithTags({@WithTag("testType:Smoke")})
@Slf4j
class SmokeTest {

    private final String targetInstance =
        StringUtils.defaultIfBlank(
            System.getenv("TEST_URL"),
            "http://localhost:4550"
        );

    @Test
    void test_should_prove_app_is_running_and_healthy() {
        Response response = SerenityRest
            .given().log().all()
            .baseUri(targetInstance)
            .header(CONTENT_TYPE, APPLICATION_JSON_VALUE)
            .get("/")
            .andReturn();

        int status = response == null ? -1 : response.statusCode();
        String body = response == null ? "<null response>" : response.body().asString();
        log.info("Smoke check TEST_URL={} status={} body={}", targetInstance, status, body);

        assertThat(status)
            .as("Smoke GET / against %s — status=%s body=%s", targetInstance, status, body)
            .isEqualTo(200);
        assertThat(body)
            .as("Welcome body from %s", targetInstance)
            .contains("Welcome to RD Common Data API");
    }
}
