package com.lb_calc_web.controller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.handler.RestExceptionHandler;
import com.lb_calc_web.security.EmployeeUserDetailsService;
import com.lb_calc_web.security.jwt.JwtService;
import com.lb_calc_web.service.ALSService;
import com.lb_calc_web.service.EmployeeService;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.service.LBCService;
import com.lb_calc_web.service.LBService;
import com.lb_calc_web.service.LCService;
import com.lb_calc_web.service.ProjectService;
import com.lb_calc_web.service.export.ProjectExcelExportService;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Проверяет HTTP-контракт валидации основных бизнес REST API. */
@WebMvcTest(
    controllers = {
      ALSRestController.class,
      LBRestController.class,
      LCRestController.class,
      LBCRestController.class,
      ProjectRestController.class
    })
@AutoConfigureMockMvc(addFilters = false)
@Import(RestExceptionHandler.class)
class BusinessRestControllerContractTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private ALSService alsService;
  @MockitoBean private EquipmentService equipmentService;
  @MockitoBean private EmployeeService employeeService;
  @MockitoBean private LBService lbService;
  @MockitoBean private LCService lcService;
  @MockitoBean private LBCService lbcService;
  @MockitoBean private ProjectService projectService;
  @MockitoBean private ProjectExcelExportService projectExcelExportService;
  @MockitoBean private SizeBounds sizeBounds;
  @MockitoBean private JwtService jwtService;
  @MockitoBean private EmployeeUserDetailsService employeeUserDetailsService;

  @Test
  void als_shouldReturnSuccessEnvelopeWithArrayData() throws Exception {
    when(alsService.findAll()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/alss"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.errors").doesNotExist());
  }

  @Test
  void lb_shouldReturnSuccessEnvelopeWithArrayData() throws Exception {
    when(lbService.findAll()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/lbs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.errors").doesNotExist());
  }

  @Test
  void lc_shouldReturnSuccessEnvelopeWithArrayData() throws Exception {
    when(lcService.findAll()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/lcs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.errors").doesNotExist());
  }

  @Test
  void lbc_shouldReturnSuccessEnvelopeWithArrayData() throws Exception {
    when(lbcService.findAll()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/lbcs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.errors").doesNotExist());
  }

  @Test
  void projects_shouldReturnSuccessEnvelopeWithArrayData() throws Exception {
    when(projectService.findAll()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/v1/projects"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data").isArray())
        .andExpect(jsonPath("$.data").isEmpty())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.errors").doesNotExist());
  }

  @Test
  void alsLB_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalidUpdate(
        "/api/v1/alss/1/lb/2",
        """
        {"type":"TYPE1","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":0,
         "countCells":3,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void alsLC_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalidUpdate(
        "/api/v1/alss/1/lc/2",
        """
        {"height":0,"width":300,"depth":500,
         "upperFrame":50,"bottomFrame":50,"colorBody":"Gray","colorDoor":"White"}
        """);
  }

  @Test
  void als_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalid(
        "/api/v1/alss",
        """
        {"height":0,"width":500,"depth":500,"upperFrame":50,
         "bottomFrame":50,"countCells":3,"colorBody":"Gray","colorDoor":"White","lbList":[],
         "lc":{"height":1940,"width":300,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Gray","colorDoor":"White"}}
        """);
  }

  @Test
  void als_shouldReturn400WhenControlModuleIsMissing() throws Exception {
    assertInvalid(
        "/api/v1/alss",
        """
        {"height":1940,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Gray","colorDoor":"White","lbList":[]}
        """);
  }

  @Test
  void lb_shouldReturn400ForNullRequestBody() throws Exception {
    assertInvalid("/api/v1/lbs", "null");
  }

  @Test
  void lc_shouldReturn400ForNullRequestBody() throws Exception {
    assertInvalid("/api/v1/lcs", "null");
  }

  @Test
  void als_shouldReturn400ForInvalidModuleOrderReferences() throws Exception {
    assertInvalid(
        "/api/v1/alss",
        """
        {"height":1940,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Gray","colorDoor":"White","lbList":[],
         "lc":{"height":1940,"width":300,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Gray","colorDoor":"White"},
         "moduleOrder":[{"type":"LB","index":0},{"type":"LC","index":0}]}
        """);
  }

  @Test
  void als_shouldReturn404WhenReplacingMissingLbcWithLc() throws Exception {
    when(alsService.replaceWithNewLCAndSaveALS(12L))
        .thenThrow(new NoSuchElementException("В ALS отсутствует модуль LBC"));

    mockMvc
        .perform(post("/api/v1/alss/12/replace-lc"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value("error"));
  }

  @Test
  void lb_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalid(
        "/api/v1/lbs",
        """
        {"type":"TYPE1","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":0,
         "countCells":3,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void lc_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalid(
        "/api/v1/lcs",
        """
        {"height":0,"width":300,"depth":500,
         "upperFrame":50,"bottomFrame":50,"colorBody":"Gray","colorDoor":"White"}
        """);
  }

  @Test
  void lbc_shouldReturn400ForInvalidGeometry() throws Exception {
    assertInvalid(
        "/api/v1/lbcs",
        """
        {"type":"TYPE1","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":20,
         "countCells":0,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void lbCatalogUpdate_shouldRejectInvalidGeometry() throws Exception {
    assertInvalidUpdate(
        "/api/v1/lbs/1",
        """
        {"type":"TYPE1","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":0,
         "countCells":3,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void lcCatalogUpdate_shouldRejectInvalidGeometry() throws Exception {
    assertInvalidUpdate(
        "/api/v1/lcs/1",
        """
        {"height":0,"width":300,"depth":500,
         "upperFrame":50,"bottomFrame":50}
        """);
  }

  @Test
  void lbcCatalogUpdate_shouldRejectInvalidGeometry() throws Exception {
    assertInvalidUpdate(
        "/api/v1/lbcs/1",
        """
        {"type":"TYPE1","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":20,
         "countCells":0,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void project_shouldCascadeValidationToAls() throws Exception {
    assertInvalid(
        "/api/v1/projects",
        """
        {"name":"Тестовый проект","company":"Заказчик",
         "alsList":[{"height":0,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"countCells":3,
         "colorBody":"Gray","colorDoor":"White","lbList":[],
         "lc":{"height":1940,"width":300,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Gray","colorDoor":"White"}}]}
        """);
  }

  @Test
  void project_shouldRejectBlankName() throws Exception {
    assertInvalid(
        "/api/v1/projects",
        """
        {"name":" ","company":"Заказчик","alsList":[]}
        """);
  }

  @Test
  void project_shouldRejectBlankCompany() throws Exception {
    assertInvalid(
        "/api/v1/projects",
        """
        {"name":"Тестовый проект","company":" ","alsList":[]}
        """);
  }

  @Test
  void lb_shouldRejectUnknownModuleType() throws Exception {
    assertInvalid(
        "/api/v1/lbs",
        """
        {"type":"UNKNOWN","height":1940,"width":500,"depth":500,
         "upperFrame":50,"bottomFrame":50,"doorThickness":20,
         "countCells":3,"directionDoorOpening":"LEFT",
         "colorBody":"Blue","colorDoor":"White"}
        """);
  }

  @Test
  void lc_shouldRejectUnknownColor() throws Exception {
    assertInvalid(
        "/api/v1/lcs",
        """
        {"height":1940,"width":300,"depth":500,
         "upperFrame":50,"bottomFrame":50,
         "colorBody":"Invisible","colorDoor":"White"}
        """);
  }


  @Test
  void lc_shouldRejectSelectedEquipmentWithNonPositiveId() throws Exception {
    assertInvalid(
        "/api/v1/lcs",
        """
        {"height":1940,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Blue","colorDoor":"White",
         "functionalConfiguration":{"access":["RFID"]},
         "selectedEquipment":[{"id":-1,"functionalType":"ACCESS",
         "purpose":"RFID","quantity":1}]}
        """);
  }

  @Test
  void lc_shouldRejectSelectedEquipmentWithoutQuantity() throws Exception {
    assertInvalid(
        "/api/v1/lcs",
        """
        {"height":1940,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Blue","colorDoor":"White",
         "functionalConfiguration":{"access":["RFID"]},
         "selectedEquipment":[{"id":502,"functionalType":"ACCESS",
         "purpose":"RFID"}]}
        """);
  }

  @Test
  void lc_shouldRejectNullSelectedEquipmentEntry() throws Exception {
    assertInvalid(
        "/api/v1/lcs",
        """
        {"height":1940,"depth":500,"upperFrame":50,"bottomFrame":50,
         "colorBody":"Blue","colorDoor":"White",
         "selectedEquipment":[null]}
        """);
  }

  @Test
  void lc_shouldAcceptEquipmentSelectionWithoutCatalogPresentationFields() throws Exception {
    when(lcService.saveLC(any(LC.class))).thenAnswer(invocation -> invocation.getArgument(0));

    mockMvc
        .perform(
            post("/api/v1/lcs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "height":1940,"depth":500,
                      "upperFrame":50,"bottomFrame":50,
                      "colorBody":"Blue","colorDoor":"White",
                      "functionalConfiguration":{
                        "display":"NONE","access":["RFID"],
                        "payment":"NONE","printer":"ABSENT"
                      },
                      "selectedEquipment":[{
                        "id":502,"functionalType":"ACCESS",
                        "purpose":"RFID","quantity":2
                      }]
                    }
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("success"))
        .andExpect(jsonPath("$.data.selectedEquipment[0].id").value(502))
        .andExpect(jsonPath("$.data.selectedEquipment[0].name").value("Выбранная модель #502"))
        .andExpect(jsonPath("$.data.selectedEquipment[0].category").value("RFID_READER"))
        .andExpect(jsonPath("$.data.selectedEquipment[0].quantity").value(2));
  }

  private void assertInvalidUpdate(String uri, String json) throws Exception {
    mockMvc
        .perform(put(uri).contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value("error"))
        .andExpect(jsonPath("$.errors").isArray())
        .andExpect(jsonPath("$.errors").isNotEmpty());
  }

  private void assertInvalid(String uri, String json) throws Exception {
    mockMvc
        .perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value("error"))
        .andExpect(jsonPath("$.errors").isArray())
        .andExpect(jsonPath("$.errors").isNotEmpty());
  }
}
