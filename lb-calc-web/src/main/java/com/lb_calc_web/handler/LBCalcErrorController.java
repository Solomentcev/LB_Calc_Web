package com.lb_calc_web.handler;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

/**
 * Формирует HTML-ответ для ошибок, возникших вне обработки MVC-контроллеров,
 * в том числе во время рендеринга Thymeleaf-шаблонов.
 */
@Controller
public class LBCalcErrorController implements ErrorController {

    /**
     * Возвращает страницу ошибки с корректным HTTP-статусом.
     *
     * <p>Если ошибка возникла при рендеринге представления, контейнер может
     * выполнить ERROR-dispatch, пока исходный статус ответа остаётся 200.
     * В таком случае неизвестная ошибка должна возвращаться как 500.</p>
     */
    @RequestMapping("/error")
    public ModelAndView handleError(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Object statusAttribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statusCode = statusAttribute instanceof Integer value
                ? value
                : response.getStatus();

        if (statusCode < 400) {
            statusCode = HttpStatus.INTERNAL_SERVER_ERROR.value();
        }

        HttpStatus status = HttpStatus.resolve(statusCode);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        response.setStatus(status.value());

        ModelAndView modelAndView = new ModelAndView("error");
        modelAndView.setStatus(status);
        modelAndView.addObject("status", status.value());
        modelAndView.addObject("error", errorMessage(status));
        return modelAndView;
    }

    private String errorMessage(HttpStatus status) {
        if (status == HttpStatus.NOT_FOUND) {
            return "Запрашиваемый ресурс не найден.";
        }
        if (status == HttpStatus.FORBIDDEN) {
            return "Недостаточно прав для выполнения операции.";
        }
        if (status == HttpStatus.UNAUTHORIZED) {
            return "Требуется авторизация.";
        }
        return "Произошла непредвиденная ошибка. Повторите попытку позже.";
    }
}
