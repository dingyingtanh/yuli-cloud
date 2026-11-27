package com.ding.controller;

import com.ding.componet.RedisComponent;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.entity.po.Info;
import com.ding.entity.query.InfoQuery;
import com.ding.mapper.InfoMapper;
import com.ding.service.impl.CodeServiceImpl;
import com.ding.service.impl.InfoServiceImpl;
import com.ding.utils.StringTools;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class EmailCodeFlowTest {
    private final ObjectMapper json = new ObjectMapper();
    private final MockHttpSession session = new MockHttpSession();

    @Test
    @SuppressWarnings("unchecked")
    void sendRegisterAndResetUseOnlyBusinessServices() throws Exception {
        String email = "visitor@example.test";
        List<String> codeCalls = new ArrayList<>();
        CodeServiceImpl codes = new CodeServiceImpl() {
            @Override
            public void sendCode(String recipient, Integer type) {
                codeCalls.add("send:" + recipient + ":" + type);
            }
            @Override
            public void checkCode(String recipient, String code) {
                codeCalls.add("check:" + recipient + ":" + code);
            }
        };
        AtomicReference<Info> stored = new AtomicReference<>();
        InfoMapper<Info, InfoQuery> users = (InfoMapper<Info, InfoQuery>)
                Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{InfoMapper.class},
                        (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "toString":
                                    return "In-memory mapper";
                                case "selectByEmail":
                                    assertEquals(email, args[0]);
                                    return stored.get();
                                case "selectByNickName":
                                    return null;
                                case "insert":
                                case "updateByEmail":
                                    stored.set((Info) args[0]);
                                    return 1;
                                default:
                                    throw new AssertionError(method.getName());
                            }
                        });
        InfoServiceImpl accounts = new InfoServiceImpl();
        ReflectionTestUtils.setField(accounts, "codeService", codes);
        ReflectionTestUtils.setField(accounts, "infoMapper", users);
        ReflectionTestUtils.setField(accounts, "redisComponent", new RedisComponent() {
            @Override
            public SysSettingsDto getSysSettingDto() {
                return new SysSettingsDto();
            }
        });
        InfoController controller = new InfoController();
        ReflectionTestUtils.setField(controller, "codeService", codes);
        ReflectionTestUtils.setField(controller, "infoService", accounts);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new AGlobalExceptionHandlerController()).build();

        call(mvc, Constants.CHECK_CODE_KEY_EMAIL,
                post("/sendEmailCode").param("email", email).param("type", "0"));
        call(mvc, Constants.CHECK_CODE_KEY, post("/register").param("email", email)
                .param("nickName", "visitor").param("password", "firstExample").param("emailCode", "first"));
        assertEquals(StringTools.encodeByMd5("firstExample"), stored.get().getPassword());
        call(mvc, Constants.CHECK_CODE_KEY, post("/resetPwd").param("email", email)
                .param("password", "secondExample").param("emailCode", "second"));
        assertEquals(StringTools.encodeByMd5("secondExample"), stored.get().getPassword());
        assertEquals(Arrays.asList("send:" + email + ":0", "check:" + email + ":first",
                "check:" + email + ":second"), codeCalls);
    }

    private void call(MockMvc mvc, String captchaKey, MockHttpServletRequestBuilder request) throws Exception {
        session.setAttribute(captchaKey, "abcd");
        byte[] response = mvc.perform(request.session(session).param("checkCode", "ABCD"))
                .andReturn().getResponse().getContentAsByteArray();
        assertEquals(200, json.readTree(response).path("code").asInt());
        assertNull(session.getAttribute(captchaKey));
    }
}
