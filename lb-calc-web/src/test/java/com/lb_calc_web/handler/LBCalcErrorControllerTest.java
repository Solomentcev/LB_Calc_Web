package com.lb_calc_web.handler;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.ModelAndView;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LBCalcErrorControllerTest {

    private final LBCalcErrorController controller = new LBCalcErrorController();

    @Test
    void returnsInternalServerErrorWhenViewRenderingFailsBeforeStatusWasSet() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        ModelAndView result = controller.handleError(request, response);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, result.getStatus());
        assertEquals(500, response.getStatus());
        assertEquals(500, result.getModel().get("status"));
    }

    @Test
    void preservesNotFoundStatusFromServletErrorDispatch() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 404);
        MockHttpServletResponse response = new MockHttpServletResponse();

        ModelAndView result = controller.handleError(request, response);

        assertEquals(HttpStatus.NOT_FOUND, result.getStatus());
        assertEquals(404, response.getStatus());
    }
}
