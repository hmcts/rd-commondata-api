package uk.gov.hmcts.reform.cdapi.oidc;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.cdapi.config.JacksonConfiguration;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;

import static org.assertj.core.api.Assertions.assertThat;

class UserInfoJacksonDecodeTest {

    private final JsonMapper mapper = JacksonConfiguration.configure(JsonMapper.builder()).build();

    @Test
    void decodesOidcUserInfoPayload() {
        String json = """
            {
              "sub": "user-1",
              "uid": "user-1",
              "name": "Test User",
              "given_name": "Test",
              "family_name": "User",
              "roles": ["crd-admin"]
            }
            """;

        UserInfo userInfo = mapper.readValue(json, UserInfo.class);

        assertThat(userInfo.getUid()).isEqualTo("user-1");
        assertThat(userInfo.getRoles()).containsExactly("crd-admin");
    }

    @Test
    void decodesWireMockStyleUserInfoPayload() {
        String json = """
            {
              "id": "user-1",
              "uid": "user-1",
              "forename": "Super",
              "surname": "User",
              "email": "dummy@email.com",
              "roles": ["crd-admin"]
            }
            """;

        UserInfo userInfo = mapper.readValue(json, UserInfo.class);

        assertThat(userInfo.getUid()).isEqualTo("user-1");
        assertThat(userInfo.getRoles()).containsExactly("crd-admin");
    }
}
