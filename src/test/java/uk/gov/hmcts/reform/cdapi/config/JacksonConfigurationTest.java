package uk.gov.hmcts.reform.cdapi.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class JacksonConfigurationTest {

    @Test
    void customizerBean_appliesBoot3CompatibleDefaults() {
        JacksonConfiguration configuration = new JacksonConfiguration();
        JsonMapperBuilderCustomizer customizer = configuration.commonDataJsonMapperCustomizer();

        JsonMapper.Builder builder = JsonMapper.builder();
        customizer.customize(builder);
        JsonMapper mapper = builder.build();

        assertThat(mapper.isEnabled(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)).isFalse();
        assertThat(mapper.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)).isFalse();
        assertThatCode(() -> mapper.readValue("{\"unknown\":true}", SimpleDto.class))
            .doesNotThrowAnyException();
    }

    private static class SimpleDto {
        public String value;
    }
}
