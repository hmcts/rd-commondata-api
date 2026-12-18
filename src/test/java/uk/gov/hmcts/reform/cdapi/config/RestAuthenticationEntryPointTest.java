package uk.gov.hmcts.reform.cdapi.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RestAuthenticationEntryPointTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Test
    void commence_writesUnauthorizedHeaderWithJsonBody() throws Exception {
        JsonMapper jsonMapper = JacksonConfiguration.configure(JsonMapper.builder()).build();
        RestAuthenticationEntryPoint entryPoint = new RestAuthenticationEntryPoint(jsonMapper);

        entryPoint.commence(request, response, new BadCredentialsException("bad token"));

        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        ArgumentCaptor<String> headerCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(headerCaptor.capture(), valueCaptor.capture());

        assertThat(headerCaptor.getValue()).isEqualTo("UnAuthorized-Token-Error");
        assertThat(valueCaptor.getValue())
            .contains("\"errorCode\":401")
            .contains("UNAUTHORIZED")
            .contains("bad token")
            .contains("Authentication Exception");
    }
}
