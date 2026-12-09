package uk.gov.hmcts.reform.cdapi.controllers.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.reform.cdapi.config.JacksonConfiguration;
import uk.gov.hmcts.reform.cdapi.controllers.CrdApiController;
import uk.gov.hmcts.reform.cdapi.exception.handler.GlobalExceptionHandler;
import uk.gov.hmcts.reform.cdapi.service.impl.CrdServiceImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Golden / negative naming proof that LOV categories stay snake_case under Jackson 3.
 */
@WebMvcTest
@WithMockUser
@ContextConfiguration(classes = {
    CrdApiController.class,
    GlobalExceptionHandler.class,
    JacksonConfiguration.class
})
class CategoryJacksonContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CrdServiceImpl crdService;

    private final JsonMapper jsonMapper = JacksonConfiguration.configure(JsonMapper.builder()).build();

    @Test
    @DisplayName("LOV response uses snake_case and rejects camelCase property names")
    void lovResponse_usesSnakeCase_notCamelCase() throws Exception {
        Category child = Category.builder()
            .categoryKey("HearingChannel")
            .key("INTER")
            .valueEn("In Person")
            .valueCy("Personol")
            .hintTextEn("hint-en")
            .hintTextCy("hint-cy")
            .lovOrder(1L)
            .parentCategory("HearingChannel")
            .parentKey("PARENT")
            .activeFlag("Y")
            .build();
        Category parent = Category.builder()
            .categoryKey("HearingChannel")
            .key("PARENT")
            .valueEn("Parent")
            .valueCy("Rhiant")
            .hintTextEn("parent-hint-en")
            .hintTextCy("parent-hint-cy")
            .lovOrder(1L)
            .parentCategory(null)
            .parentKey(null)
            .activeFlag("Y")
            .externalReferenceType("EXT")
            .externalReference("REF-1")
            .childNodes(List.of(child))
            .build();

        given(crdService.retrieveListOfValuesByCategory(any())).willReturn(List.of(parent));

        MvcResult result = mockMvc.perform(get("/refdata/commondata/lov/categories/{categoryId}", "HearingChannel")
                                               .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.list_of_values[0].category_key").value("HearingChannel"))
            .andExpect(jsonPath("$.list_of_values[0].value_en").value("Parent"))
            .andExpect(jsonPath("$.list_of_values[0].hint_text_en").value("parent-hint-en"))
            .andExpect(jsonPath("$.list_of_values[0].lov_order").value(1))
            .andExpect(jsonPath("$.list_of_values[0].active_flag").value("Y"))
            .andExpect(jsonPath("$.list_of_values[0].external_reference_type").value("EXT"))
            .andExpect(jsonPath("$.list_of_values[0].external_reference").value("REF-1"))
            .andExpect(jsonPath("$.list_of_values[0].child_nodes[0].category_key").value("HearingChannel"))
            .andExpect(jsonPath("$.list_of_values[0].child_nodes[0].value_en").value("In Person"))
            .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body)
            .contains("\"category_key\"")
            .contains("\"value_en\"")
            .contains("\"hint_text_en\"")
            .contains("\"lov_order\"")
            .contains("\"active_flag\"")
            .contains("\"child_nodes\"")
            .contains("\"external_reference_type\"")
            .contains("\"external_reference\"")
            .doesNotContain("\"categoryKey\"")
            .doesNotContain("\"valueEn\"")
            .doesNotContain("\"hintTextEn\"")
            .doesNotContain("\"lovOrder\"")
            .doesNotContain("\"activeFlag\"")
            .doesNotContain("\"childNodes\"")
            .doesNotContain("\"externalReferenceType\"")
            .doesNotContain("\"externalReference\"");

        Categories roundTrip = jsonMapper.readValue(body, Categories.class);
        assertThat(roundTrip.getListOfCategory()).hasSize(1);
        assertThat(roundTrip.getListOfCategory().get(0).getCategoryKey()).isEqualTo("HearingChannel");
        assertThat(roundTrip.getListOfCategory().get(0).getValueEn()).isEqualTo("Parent");
        assertThat(roundTrip.getListOfCategory().get(0).getChildNodes()).hasSize(1);
        assertThat(roundTrip.getListOfCategory().get(0).getChildNodes().get(0).getKey()).isEqualTo("INTER");
    }
}
