package uk.gov.hmcts.reform.cdapi.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.cdapi.domain.CaseFlag;
import uk.gov.hmcts.reform.cdapi.domain.CaseFlagDto;
import uk.gov.hmcts.reform.cdapi.domain.FlagDetail;
import uk.gov.hmcts.reform.cdapi.domain.ListOfValue;
import uk.gov.hmcts.reform.cdapi.exception.ResourceNotFoundException;
import uk.gov.hmcts.reform.cdapi.repository.CaseFlagRepository;
import uk.gov.hmcts.reform.cdapi.repository.ListOfVenueRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.cdapi.controllers.constant.Constant.FLAG_PF0015;
import static uk.gov.hmcts.reform.cdapi.controllers.constant.Constant.FLAG_RA0042;
import static uk.gov.hmcts.reform.cdapi.service.impl.CaseFlagServiceImpl.IGNORE_JSON;

@ExtendWith(MockitoExtension.class)
class CaseFlagServiceImplTest {

    @InjectMocks
    CaseFlagServiceImpl caseFlagService;

    @Mock
    CaseFlagRepository caseFlagRepository;

    @Mock
    ListOfVenueRepository listOfVenueRepository;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(caseFlagService, "flaglistLov",
                                     Arrays.asList("PF0015", "RA0042")
        );
        ReflectionTestUtils.setField(caseFlagService, "otherFlagCodeSuppressions", "");
    }

    @ParameterizedTest
    @CsvSource({
        "XXXX,,N,N",
        "XXXX,PARTY,null,null",
        "XXXX,CASE,n,n"
    })
    void testGetCaseFlag_ByServiceId_Returns200(String serviceId,String flagType,String welshRequired,
                                                String availableExternalFlag) {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());
        var caseFlag = caseFlagService
            .retrieveCaseFlagByServiceId(serviceId, flagType, welshRequired, availableExternalFlag);
        assertNotNull(caseFlag);
        assertEquals(1, caseFlag.getFlags().size());
        if (!(flagType == null)) {
            assertEquals(flagType, caseFlag.getFlags().get(0).getFlagDetails().get(0).getName());
        } else {
            assertEquals(2, caseFlag.getFlags().get(0).getFlagDetails().size());
        }

        verify(caseFlagRepository, times(1)).findAll(anyString());
    }

    @Test
    void testGetCaseFlag_ByServiceIdAndWelshRequiredAsY() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());
        assertThrows(ResourceNotFoundException.class, () ->
            caseFlagService.retrieveCaseFlagByServiceId("XXXX", "TEST", "y", "n"));
    }

    @ParameterizedTest
    @CsvSource({
        "XXXX,PARTY,N,false",
        "XXXX,PARTY,Y,true",
        "XXXX,PARTY,N,false"
    })
    void testGetCaseFlags(String serviceId, String flagType, String welshRequired, boolean flag) {
        when(caseFlagRepository.findAll(anyString()))
            .thenReturn(getCaseFlagDtoListWithLanguageInterpreter());
        when(listOfVenueRepository.findListOfValues(anyString()))
            .thenReturn(getListOfValuesForLanguageInterPreter(flag));
        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId(serviceId, flagType, welshRequired, "");
        assertNotNull(caseFlag);
        verify(caseFlagRepository, times(1)).findAll(anyString());
        verify(listOfVenueRepository, times(1)).findListOfValues(anyString());
        verifyListOfValuesResponse(caseFlag, flag);
    }

    @Test
    void testGetCaseFlag_WhenNoDataFound_return404() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());
        assertThrows(
            ResourceNotFoundException.class,
            () -> caseFlagService.retrieveCaseFlagByServiceId("XXXX", "Hello", "", "")
        );
    }

    @ParameterizedTest
    @CsvSource({
        "XXXX,Y,N",
        "XXXX,N,N",
        "XXXX,N,Y",
        "XXXX,Y,Y",
        "XXXX,N,N"
    })
    void testGetCaseFlag_ByServiceIWithWelshRequired200(String serviceId, String welshRequired,
                                                                   String availableExternalFlag) {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId(
            serviceId, "", welshRequired, availableExternalFlag);
        assertNotNull(caseFlag);
        assertEquals(1, caseFlag.getFlags().size());
        assertEquals(2, caseFlag.getFlags().get(0).getFlagDetails().size());
        verify(caseFlagRepository, times(1)).findAll(anyString());
        caseFlag.getFlags().forEach(caseFlagObj -> {
            for (FlagDetail flagDetail : caseFlagObj.getFlagDetails()) {
                if (("N").equals(welshRequired)) {
                    assertEquals(IGNORE_JSON, flagDetail.getNameCy());
                }
                assertNotNull(flagDetail.getDefaultStatus());
                assertNotNull(flagDetail.getExternallyAvailable());
                assertTrue(flagDetail.getExternallyAvailable());
            }
        });
    }

    @Test
    void testGetCaseFlag_ByServiceIWithFlagDetailsNull_Returns200() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getEmptyCaseFlagDtoList(getCaseFlagDtoList()));
        when(listOfVenueRepository.findListOfValues(anyString()))
            .thenReturn(getListOfValuesForLanguageInterPreter(false));

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "Y");
        assertNotNull(caseFlag);
        assertEquals(1, caseFlag.getFlags().size());
        assertEquals(2, caseFlag.getFlags().get(0).getFlagDetails().size());
        verify(caseFlagRepository, times(1)).findAll(anyString());
        caseFlag.getFlags().forEach(caseFlagObj -> {
            for (FlagDetail flagDetail : caseFlagObj.getFlagDetails()) {
                assertNotNull(flagDetail.getDefaultStatus());
                assertNotNull(flagDetail.getExternallyAvailable());
            }
        });
    }

    @Test
    @DisplayName("Positive scenario -Should return 200 with Welsh-Required=N and available-externally=N")
    void testGetCaseFlag_ByServiceIWithWelshRequiredIsNandAvailableExternallyIsN_Returns200() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());
        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");
        assertNotNull(caseFlag);
        assertEquals(1, caseFlag.getFlags().size());
        assertEquals(2, caseFlag.getFlags().get(0).getFlagDetails().size());
        verify(caseFlagRepository, times(1)).findAll(anyString());
        caseFlag.getFlags().forEach(caseFlagObj -> {
            for (FlagDetail flagDetail : caseFlagObj.getFlagDetails()) {
                assertEquals(IGNORE_JSON, flagDetail.getNameCy());
                assertNotNull(flagDetail.getDefaultStatus());
                assertNotNull(flagDetail.getExternallyAvailable());
            }
        });
    }

    @Test
    void testGetCaseFlag_PopulatesCodePathIncludingOtherFlag() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");

        var topLevelParty = caseFlag.getFlags().get(0).getFlagDetails().stream()
            .filter(flagDetail -> "PARTY".equals(flagDetail.getName()))
            .findFirst()
            .orElseThrow();
        var reasonableAdjustment = topLevelParty.getChildFlags().stream()
            .filter(flagDetail -> "REASONABLE ADJUSTMENT".equals(flagDetail.getName()))
            .findFirst()
            .orElseThrow();
        final var childOfReasonableAdjustment = reasonableAdjustment.getChildFlags().stream()
            .filter(flagDetail -> "FLAG001".equals(flagDetail.getFlagCode()))
            .findFirst()
            .orElseThrow();
        final var otherFlag = reasonableAdjustment.getChildFlags().stream()
            .filter(flagDetail -> "OT0001".equals(flagDetail.getFlagCode()))
            .findFirst()
            .orElseThrow();

        assertIterableEquals(List.of(""), topLevelParty.getPath());
        assertIterableEquals(List.of(""), topLevelParty.getCodePath());
        assertIterableEquals(List.of("PARTY"), reasonableAdjustment.getPath());
        assertIterableEquals(List.of("CATEGORY"), reasonableAdjustment.getCodePath());
        assertIterableEquals(List.of("PARTY", "REASONABLE ADJUSTMENT"), childOfReasonableAdjustment.getPath());
        assertIterableEquals(List.of("CATEGORY", "RA_PARENT"), childOfReasonableAdjustment.getCodePath());
        assertIterableEquals(childOfReasonableAdjustment.getPath(), otherFlag.getPath());
        assertIterableEquals(childOfReasonableAdjustment.getCodePath(), otherFlag.getCodePath());
    }

    @Test
    void testGetCaseFlag_PreservesSlashesWithinPathNames() {
        var caseFlagDtoList = getCaseFlagDtoList();
        caseFlagDtoList.stream()
            .filter(dto -> "FLAG001".equals(dto.getFlagCode()))
            .findFirst()
            .orElseThrow()
            .setCategoryPath(
                "PARTY|REASONABLE ADJUSTMENT|"
                    + "Hearing%7C Enhancement System (Hearing%2FInduction Loop, Infrared Receiver)"
            );
        when(caseFlagRepository.findAll(anyString())).thenReturn(caseFlagDtoList);

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");
        var party = getFlagDetailByName(caseFlag, "PARTY");
        var adjustment = getChildFlagByName(party, "REASONABLE ADJUSTMENT");
        var childFlag = getChildFlagByName(adjustment, "CHILD OF REASONABLE ADJUSTMENT");

        assertIterableEquals(
            List.of(
                "PARTY",
                "REASONABLE ADJUSTMENT",
                "Hearing| Enhancement System (Hearing/Induction Loop, Infrared Receiver)"
            ),
            childFlag.getPath()
        );
    }

    @Test
    void testGetCaseFlag_WithNoSuppressions_KeepsExistingOtherFlags() {
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");

        assertEquals(2, countFlagsByCode(caseFlag, "OT0001"));
    }

    @Test
    void testGetCaseFlag_WithOneSuppression_SuppressesOneOtherFlag() {
        ReflectionTestUtils.setField(caseFlagService, "otherFlagCodeSuppressions", "RA_NATIVE");
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoList());

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");

        var topLevelParty = getFlagDetailByName(caseFlag, "PARTY");
        var reasonableAdjustment = getChildFlagByName(topLevelParty, "REASONABLE ADJUSTMENT");

        assertEquals(1, countFlagsByCode(caseFlag, "OT0001"));
        assertTrue(containsFlagCode(topLevelParty.getChildFlags(), "OT0001"));
        assertFalse(containsFlagCode(reasonableAdjustment.getChildFlags(), "OT0001"));
    }

    @Test
    void testGetCaseFlag_WithManySuppressions_SuppressesManyOtherFlags() {
        ReflectionTestUtils.setField(caseFlagService, "otherFlagCodeSuppressions", "RA_NATIVE, SN_NATIVE");
        when(caseFlagRepository.findAll(anyString())).thenReturn(getCaseFlagDtoListWithMultipleSuppressibleBranches());

        var caseFlag = caseFlagService.retrieveCaseFlagByServiceId("XXXX", "", "N", "N");

        var topLevelParty = getFlagDetailByName(caseFlag, "PARTY");
        var reasonableAdjustment = getChildFlagByName(topLevelParty, "REASONABLE ADJUSTMENT");
        final var supportNeeds = getChildFlagByName(topLevelParty, "SUPPORT NEEDS");

        assertEquals(1, countFlagsByCode(caseFlag, "OT0001"));
        assertTrue(containsFlagCode(topLevelParty.getChildFlags(), "OT0001"));
        assertFalse(containsFlagCode(reasonableAdjustment.getChildFlags(), "OT0001"));
        assertFalse(containsFlagCode(supportNeeds.getChildFlags(), "OT0001"));
    }

    @Test
    @DisplayName("Add child level flag adds nothing on special conditions")
    void testAddChildLevelFlagContinuesWithoutAddingAnything() {
        CaseFlagDto flagDto = new CaseFlagDto();
        flagDto.setExternallyAvailable(false);
        flagDto.setIsParent(false);
        List<CaseFlagDto> dataList = List.of(flagDto);
        List<FlagDetail> flagDetails = new ArrayList<>();

        caseFlagService.addChildLevelFlag(dataList, flagDetails, "", true);
        assertEquals(0, flagDetails.size());
    }

    List<CaseFlagDto> getEmptyCaseFlagDtoList(List<CaseFlagDto> caseFlagDtoList) {
        var caseFlagDto6 = new CaseFlagDto();
        caseFlagDto6.setFlagCode("CATEGORY");
        caseFlagDto6.setCategoryId(4);
        caseFlagDto6.setCategoryPath("CASE");
        caseFlagDto6.setId(5);
        caseFlagDto6.setHearingRelevant(true);
        caseFlagDto6.setRequestReason(false);
        caseFlagDto6.setValueEn("COMPLEX CASE");
        caseFlagDto6.setValueCy("");
        caseFlagDto6.setIsParent(false);
        caseFlagDto6.setExternallyAvailable(false);
        caseFlagDto6.setDefaultStatus("Requested");
        var caseFlagDto3 = new CaseFlagDto();
        caseFlagDto3.setFlagCode("PF0015");
        caseFlagDto3.setCategoryId(2);
        caseFlagDto3.setCategoryPath("PARTY|REASONABLE ADJUSTMENT");
        caseFlagDto3.setId(3);
        caseFlagDto3.setHearingRelevant(true);
        caseFlagDto3.setRequestReason(false);
        caseFlagDto3.setValueEn("CHILD OF REASONABLE ADJUSTMENT");
        caseFlagDto3.setValueCy("");
        caseFlagDto3.setIsParent(false);
        caseFlagDto3.setExternallyAvailable(true);
        caseFlagDto3.setDefaultStatus("Requested");
        caseFlagDtoList.add(caseFlagDto3);
        return caseFlagDtoList;
    }

    List<CaseFlagDto> getCaseFlagDtoList() {
        var caseFlagDto1 = new CaseFlagDto();
        caseFlagDto1.setFlagCode("CATEGORY");
        caseFlagDto1.setCategoryId(0);
        caseFlagDto1.setCategoryPath("");
        caseFlagDto1.setId(1);
        caseFlagDto1.setHearingRelevant(true);
        caseFlagDto1.setRequestReason(false);
        caseFlagDto1.setValueEn("PARTY");
        caseFlagDto1.setValueCy("");
        caseFlagDto1.setIsParent(true);
        caseFlagDto1.setFlagCode("CATEGORY");
        caseFlagDto1.setCategoryCodePath("");
        caseFlagDto1.setExternallyAvailable(true);
        caseFlagDto1.setDefaultStatus("Requested");

        var caseFlagDto2 = new CaseFlagDto();
        caseFlagDto2.setFlagCode("RA_PARENT");
        caseFlagDto2.setNativeFlagCode("RA_NATIVE");
        caseFlagDto2.setCategoryId(1);
        caseFlagDto2.setCategoryPath("PARTY");
        caseFlagDto2.setCategoryCodePath("CATEGORY");
        caseFlagDto2.setId(2);
        caseFlagDto2.setHearingRelevant(true);
        caseFlagDto2.setRequestReason(false);
        caseFlagDto2.setValueEn("REASONABLE ADJUSTMENT");
        caseFlagDto2.setValueCy("");
        caseFlagDto2.setIsParent(true);
        caseFlagDto2.setExternallyAvailable(true);
        caseFlagDto2.setDefaultStatus("Active");

        var caseFlagDto3 = new CaseFlagDto();
        caseFlagDto3.setFlagCode("FLAG001");
        caseFlagDto3.setCategoryId(2);
        caseFlagDto3.setCategoryPath("PARTY|REASONABLE ADJUSTMENT");
        caseFlagDto3.setCategoryCodePath("CATEGORY/RA_PARENT");
        caseFlagDto3.setId(3);
        caseFlagDto3.setHearingRelevant(true);
        caseFlagDto3.setRequestReason(false);
        caseFlagDto3.setValueEn("CHILD OF REASONABLE ADJUSTMENT");
        caseFlagDto3.setValueCy("");
        caseFlagDto3.setIsParent(false);
        caseFlagDto3.setExternallyAvailable(true);
        caseFlagDto3.setDefaultStatus("Requested");

        var caseFlagDto4 = new CaseFlagDto();
        caseFlagDto4.setFlagCode("CATEGORY");
        caseFlagDto4.setCategoryId(0);
        caseFlagDto4.setCategoryPath("");
        caseFlagDto4.setCategoryCodePath("");
        caseFlagDto4.setId(4);
        caseFlagDto4.setHearingRelevant(true);
        caseFlagDto4.setRequestReason(false);
        caseFlagDto4.setValueEn("CASE");
        caseFlagDto4.setValueCy("");
        caseFlagDto4.setIsParent(false);
        caseFlagDto4.setExternallyAvailable(true);
        caseFlagDto4.setDefaultStatus("Active");

        var caseFlagDto5 = new CaseFlagDto();
        caseFlagDto5.setFlagCode("CATEGORY");
        caseFlagDto5.setCategoryId(4);
        caseFlagDto5.setCategoryPath("CASE");
        caseFlagDto5.setCategoryCodePath("CATEGORY");
        caseFlagDto5.setId(5);
        caseFlagDto5.setHearingRelevant(true);
        caseFlagDto5.setRequestReason(false);
        caseFlagDto5.setValueEn("COMPLEX CASE");
        caseFlagDto5.setValueCy("");
        caseFlagDto5.setIsParent(false);
        caseFlagDto5.setExternallyAvailable(true);
        caseFlagDto5.setDefaultStatus("Requested");


        var caseFlagDtoList = new ArrayList<CaseFlagDto>();
        caseFlagDtoList.add(caseFlagDto1);
        caseFlagDtoList.add(caseFlagDto2);
        caseFlagDtoList.add(caseFlagDto3);
        caseFlagDtoList.add(caseFlagDto4);
        caseFlagDtoList.add(caseFlagDto5);
        return caseFlagDtoList;
    }

    List<CaseFlagDto> getCaseFlagDtoListWithLanguageInterpreter() {
        var caseFlagDto1 = new CaseFlagDto();
        caseFlagDto1.setFlagCode("CATEGORY");
        caseFlagDto1.setCategoryId(0);
        caseFlagDto1.setCategoryPath("");
        caseFlagDto1.setId(1);
        caseFlagDto1.setHearingRelevant(true);
        caseFlagDto1.setRequestReason(false);
        caseFlagDto1.setValueEn("PARTY");
        caseFlagDto1.setValueCy("PARTY");
        caseFlagDto1.setIsParent(true);
        caseFlagDto1.setCategoryCodePath("");

        var caseFlagDto2 = new CaseFlagDto();
        caseFlagDto2.setFlagCode("PF0015");
        caseFlagDto2.setCategoryId(1);
        caseFlagDto2.setCategoryPath("PARTY");
        caseFlagDto2.setCategoryCodePath("CATEGORY");
        caseFlagDto2.setId(3);
        caseFlagDto2.setHearingRelevant(true);
        caseFlagDto2.setRequestReason(false);
        caseFlagDto2.setValueEn("Language Interpreter");
        caseFlagDto2.setValueCy("Language Interpreter");
        caseFlagDto2.setIsParent(false);
        caseFlagDto1.setExternallyAvailable(false);
        caseFlagDto1.setDefaultStatus("Requested");

        var caseFlagDtoList = new ArrayList<CaseFlagDto>();
        caseFlagDtoList.add(caseFlagDto1);
        caseFlagDtoList.add(caseFlagDto2);

        return caseFlagDtoList;
    }

    List<CaseFlagDto> getCaseFlagDtoListWithMultipleSuppressibleBranches() {
        var caseFlagDto1 = new CaseFlagDto();
        caseFlagDto1.setFlagCode("CATEGORY");
        caseFlagDto1.setCategoryId(0);
        caseFlagDto1.setCategoryPath("");
        caseFlagDto1.setCategoryCodePath("");
        caseFlagDto1.setId(1);
        caseFlagDto1.setHearingRelevant(true);
        caseFlagDto1.setRequestReason(false);
        caseFlagDto1.setValueEn("PARTY");
        caseFlagDto1.setValueCy("");
        caseFlagDto1.setIsParent(true);
        caseFlagDto1.setExternallyAvailable(true);
        caseFlagDto1.setDefaultStatus("Requested");

        var caseFlagDto2 = new CaseFlagDto();
        caseFlagDto2.setFlagCode("RA_PARENT");
        caseFlagDto2.setNativeFlagCode("RA_NATIVE");
        caseFlagDto2.setCategoryId(1);
        caseFlagDto2.setCategoryPath("PARTY");
        caseFlagDto2.setCategoryCodePath("CATEGORY");
        caseFlagDto2.setId(2);
        caseFlagDto2.setHearingRelevant(true);
        caseFlagDto2.setRequestReason(false);
        caseFlagDto2.setValueEn("REASONABLE ADJUSTMENT");
        caseFlagDto2.setValueCy("");
        caseFlagDto2.setIsParent(true);
        caseFlagDto2.setExternallyAvailable(true);
        caseFlagDto2.setDefaultStatus("Active");

        var caseFlagDto3 = new CaseFlagDto();
        caseFlagDto3.setFlagCode("FLAG001");
        caseFlagDto3.setCategoryId(2);
        caseFlagDto3.setCategoryPath("PARTY|REASONABLE ADJUSTMENT");
        caseFlagDto3.setCategoryCodePath("CATEGORY/RA_PARENT");
        caseFlagDto3.setId(3);
        caseFlagDto3.setHearingRelevant(true);
        caseFlagDto3.setRequestReason(false);
        caseFlagDto3.setValueEn("CHILD OF REASONABLE ADJUSTMENT");
        caseFlagDto3.setValueCy("");
        caseFlagDto3.setIsParent(false);
        caseFlagDto3.setExternallyAvailable(true);
        caseFlagDto3.setDefaultStatus("Requested");

        var caseFlagDto4 = new CaseFlagDto();
        caseFlagDto4.setFlagCode("RB_PARENT");
        caseFlagDto4.setNativeFlagCode("SN_NATIVE");
        caseFlagDto4.setCategoryId(1);
        caseFlagDto4.setCategoryPath("PARTY");
        caseFlagDto4.setCategoryCodePath("CATEGORY");
        caseFlagDto4.setId(4);
        caseFlagDto4.setHearingRelevant(true);
        caseFlagDto4.setRequestReason(false);
        caseFlagDto4.setValueEn("SUPPORT NEEDS");
        caseFlagDto4.setValueCy("");
        caseFlagDto4.setIsParent(true);
        caseFlagDto4.setExternallyAvailable(true);
        caseFlagDto4.setDefaultStatus("Active");

        var caseFlagDto5 = new CaseFlagDto();
        caseFlagDto5.setFlagCode("FLAG002");
        caseFlagDto5.setCategoryId(4);
        caseFlagDto5.setCategoryPath("PARTY|SUPPORT NEEDS");
        caseFlagDto5.setCategoryCodePath("CATEGORY/RB_PARENT");
        caseFlagDto5.setId(5);
        caseFlagDto5.setHearingRelevant(true);
        caseFlagDto5.setRequestReason(false);
        caseFlagDto5.setValueEn("CHILD OF SUPPORT NEEDS");
        caseFlagDto5.setValueCy("");
        caseFlagDto5.setIsParent(false);
        caseFlagDto5.setExternallyAvailable(true);
        caseFlagDto5.setDefaultStatus("Requested");

        return new ArrayList<>(List.of(caseFlagDto1, caseFlagDto2, caseFlagDto3, caseFlagDto4, caseFlagDto5));
    }

    private List<ListOfValue> getListOfValuesForLanguageInterPreter(boolean isWelshRequired) {
        var list = new ListOfValue();
        list.setId("1");
        list.setKey("EN");
        list.setValue("ENGLISH");
        if (isWelshRequired) {
            list.setValueCy("CY ENGLISH");
        } else {
            list.setValueCy(IGNORE_JSON);
        }

        var listOfValues = new ArrayList<ListOfValue>();
        listOfValues.add(list);
        return listOfValues;
    }

    private List<ListOfValue> getListOfValuesForSignLanguage(boolean isWelshRequired) {
        var list = new ListOfValue();
        list.setId("2");
        list.setKey("AF");
        list.setValue("AFRICAN");
        if (isWelshRequired) {
            list.setValueCy("CY AFRICAN");
        } else {
            list.setValueCy(IGNORE_JSON);
        }
        var listOfValues = new ArrayList<ListOfValue>();
        listOfValues.add(list);
        return listOfValues;
    }

    private void verifyListOfValuesResponse(CaseFlag caseFlag, boolean isWelshRequired) {
        for (FlagDetail flagDetail : caseFlag.getFlags()
            .get(0).getFlagDetails().get(0).getChildFlags()) {
            if (flagDetail.getListOfValues() != null) {
                assertEquals(1, flagDetail.getListOfValuesLength());
            }
            if (flagDetail.getFlagCode().equals(FLAG_RA0042)) {
                assertNull(flagDetail.getChildFlags());
                assertEquals(getListOfValuesForSignLanguage(isWelshRequired), flagDetail.getListOfValues());
            }
            if (flagDetail.getFlagCode().equals(FLAG_PF0015)) {
                assertNull(flagDetail.getChildFlags());
                assertEquals(getListOfValuesForLanguageInterPreter(isWelshRequired), flagDetail.getListOfValues());
            }
        }
        assertEquals(2, caseFlag.getFlags()
            .get(0).getFlagDetails().get(0).getChildFlags().size());
    }

    private long countFlagsByCode(CaseFlag caseFlag, String flagCode) {
        return caseFlag.getFlags().stream()
            .flatMap(flag -> flag.getFlagDetails().stream())
            .mapToLong(flagDetail -> countFlagsByCode(flagDetail, flagCode))
            .sum();
    }

    private long countFlagsByCode(FlagDetail flagDetail, String flagCode) {
        long currentCount = flagCode.equals(flagDetail.getFlagCode()) ? 1 : 0;
        if (flagDetail.getChildFlags() == null) {
            return currentCount;
        }
        return currentCount + flagDetail.getChildFlags().stream()
            .mapToLong(childFlag -> countFlagsByCode(childFlag, flagCode))
            .sum();
    }

    private FlagDetail getFlagDetailByName(CaseFlag caseFlag, String name) {
        return caseFlag.getFlags().get(0).getFlagDetails().stream()
            .filter(flagDetail -> name.equals(flagDetail.getName()))
            .findFirst()
            .orElseThrow();
    }

    private FlagDetail getChildFlagByName(FlagDetail parentFlag, String name) {
        return parentFlag.getChildFlags().stream()
            .filter(flagDetail -> name.equals(flagDetail.getName()))
            .findFirst()
            .orElseThrow();
    }

    private boolean containsFlagCode(List<FlagDetail> flagDetails, String flagCode) {
        return flagDetails.stream().anyMatch(flagDetail -> flagCode.equals(flagDetail.getFlagCode()));
    }
}
