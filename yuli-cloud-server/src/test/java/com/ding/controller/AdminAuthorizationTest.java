package com.ding.controller;

import com.ding.aspect.GlobalOperatcionAspect;
import com.ding.componet.RedisComponent;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.SysSettingsDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminAuthorizationTest {
    private final ObjectMapper json = new ObjectMapper();
    private final InMemorySettings settings = new InMemorySettings();
    private MockMvc mvc;

    @BeforeEach
    void createControllers() {
        AdminController admin = new AdminController();
        admin.redisComponent = settings;
        mvc = MockMvcBuilders.standaloneSetup(withAspect(admin), withAspect(new InfoController()))
                .setControllerAdvice(new AGlobalExceptionHandlerController())
                .build();
    }

    private Object withAspect(Object controller) {
        AspectJProxyFactory factory = new AspectJProxyFactory(controller);
        factory.addAspect(GlobalOperatcionAspect.class);
        return factory.getProxy();
    }

    private MockHttpSession session(Boolean admin) {
        SessionWebUserDto user = new SessionWebUserDto();
        user.setUserId("test-user");
        user.setIsAdmin(admin);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(Constants.SESSION_KEY, user);
        return session;
    }

    private JsonNode perform(MockHttpServletRequestBuilder request) throws Exception {
        byte[] body = mvc.perform(request).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(body);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/getSysSettings", "/saveSysSettings", "/loadUserList", "/updateUserStatus",
            "/updateUserSpace", "/loadFileList", "/getFolderInfo", "/getFile/owner/file",
            "/ts/getVideoInfo/owner/file", "/createDownloadUrl/owner/file", "/download/code", "/delFile"
    })
    void rejectsAnonymousAndNonAdminSessions(String endpoint) throws Exception {
        String path = "/admin" + endpoint;
        assertEquals(901, perform(post(path)).path("code").asInt());
        assertEquals(404, perform(post(path).session(session(false))).path("code").asInt());
        assertEquals(0, settings.calls);
    }

    @Test
    void rejectsSessionWithMissingRole() throws Exception {
        assertEquals(404, perform(post("/admin/getSysSettings").session(session(null))).path("code").asInt());
        assertEquals(0, settings.calls);
    }

    @Test
    void administratorCanWriteAndReadSettings() throws Exception {
        MockHttpSession admin = session(true);
        JsonNode save = perform(post("/admin/saveSysSettings").session(admin)
                .param("registerEmailTitle", "test").param("registerEmailContent", "test %s")
                .param("userInitUseSpace", "64"));
        assertEquals(200, save.path("code").asInt());
        JsonNode read = perform(post("/admin/getSysSettings").session(admin));
        assertEquals(200, read.path("code").asInt());
        assertEquals(64, read.path("data").path("userInitUseSpace").asInt());
        assertEquals(2, settings.calls);
    }

    @Test
    void normalUserCanReadTheirSession() throws Exception {
        JsonNode result = perform(post("/getUserInfo").session(session(false)));
        assertEquals(200, result.path("code").asInt());
        assertEquals("test-user", result.path("data").path("userId").asText());
    }

    @Test
    void loginCaptchaIsPublic() throws Exception {
        MockHttpSession anonymous = new MockHttpSession();
        byte[] image = mvc.perform(post("/checkCode").session(anonymous)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertNotNull(ImageIO.read(new ByteArrayInputStream(image)));
        assertNotNull(anonymous.getAttribute(Constants.CHECK_CODE_KEY));
    }

    private static class InMemorySettings extends RedisComponent {
        private SysSettingsDto saved;
        private int calls;

        @Override
        public SysSettingsDto getSysSettingDto() {
            calls++;
            return saved;
        }

        @Override
        public void saveSysSettingsDto(SysSettingsDto value) {
            calls++;
            saved = value;
        }
    }
}
