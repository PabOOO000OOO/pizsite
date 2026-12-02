package com.example.shop.common;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Подставляет CurrentUser в параметры контроллеров из заголовков, выставленных шлюзом. */
public class CurrentUserResolver implements HandlerMethodArgumentResolver {
    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return CurrentUser.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                  NativeWebRequest request, WebDataBinderFactory binderFactory) {
        String id = request.getHeader(CurrentUser.HEADER_ID);
        if (id == null || id.isBlank()) {
            throw ApiException.unauthorized("Authentication required");
        }
        String name = request.getHeader(CurrentUser.HEADER_NAME);
        String role = request.getHeader(CurrentUser.HEADER_ROLE);
        return new CurrentUser(Integer.parseInt(id), name, role == null ? "" : role);
    }
}
