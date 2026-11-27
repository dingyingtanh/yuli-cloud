package com.ding.controller;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.mock.web.MockServletContext;
import org.springframework.stereotype.Controller;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeRoutesTest {
    @Test
    void applicationControllerScanDoesNotPublishCodeRecordOperations() {
        try (GenericWebApplicationContext context = new GenericWebApplicationContext(new MockServletContext())) {
            ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(context, false);
            scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
            scanner.scan("com.ding.controller");
            for (String name : context.getBeanDefinitionNames()) {
                context.getBeanFactory().getBeanDefinition(name).setLazyInit(true);
            }
            context.refresh();

            RequestMappingHandlerMapping mappings = new RequestMappingHandlerMapping();
            mappings.setApplicationContext(context);
            mappings.afterPropertiesSet();
            Set<String> paths = new HashSet<>();
            mappings.getHandlerMethods().keySet().forEach(mapping -> paths.addAll(mapping.getPatternValues()));
            assertTrue(paths.contains("/checkCode"));
            assertTrue(paths.contains("/sendEmailCode"));
            for (String operation : Arrays.asList("loadDataList", "add", "addBatch", "addOrUpdateBatch",
                    "getCodeByEmailAndCode", "updateCodeByEmailAndCode", "deleteCodeByEmailAndCode")) {
                assertFalse(paths.contains("/code/" + operation), operation);
                assertFalse(paths.contains("/" + operation), operation);
            }
        }
    }
}
