package com.ding.controller;

import com.ding.aspect.GlobalOperatcionAspect;
import com.ding.componet.RedisComponent;
import com.ding.componet.RedisUtils;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.FileShareMapper;
import com.ding.service.FileInfoService;
import com.ding.service.ShareAccessService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class AuthorizedMediaTest {
    private final Map<String, FileInfo> files = new HashMap<>();
    private final Map<String, FileShare> shares = new HashMap<>();
    private final MemoryRedis redis = new MemoryRedis();
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;
    private MockHttpSession viewer;
    private MockHttpSession admin;

    @TempDir Path temp;

    @BeforeEach
    void setup() throws Exception {
        FileShare share = new FileShare();
        share.setShareId("share");
        share.setUserId("owner");
        share.setFileId("folder");
        shares.put("share", share);
        addFile("folder", "0", 1, 0, null);
        addFile("nested", "folder", 1, 0, null);
        addFile("image", "nested", 0, 3, "202601/image.jpg");
        files.get("image").setFileCover("202601/thumb.jpg");
        addFile("video", "nested", 0, 1, "202601/physical.mp4");
        addFile("copy", "nested", 0, 1, "202601/physical.mp4");
        putFile("202601/image.jpg", "image bytes");
        putFile("202601/thumb.jpg", "thumbnail bytes");
        putFile("202601/physical/index.m3u8", "#EXTM3U\n#EXTINF:1,\noriginal_0000.ts\n#EXT-X-ENDLIST\n");
        putFile("202601/physical/original_0000.ts", "segment bytes");
        putFile("202601/physical/other_0000.ts", "not in playlist");

        FileInfoService fileService = lookup(FileInfoService.class, "getFileInfoByFileIdAndUserId", this::lookupFile);
        ShareAccessService access = new ShareAccessService(
                lookup(FileShareMapper.class, "selectByShareId", args -> shares.get(args[0])),
                lookup(FileInfoMapper.class, "selectByFileIdAndUserId", this::lookupFile));
        RedisComponent tickets = new RedisComponent();
        ReflectionTestUtils.setField(tickets, "redisUtils", redis);
        AppConfig config = new AppConfig();
        ReflectionTestUtils.setField(config, "projectFolder", temp.toString());
        WebShareController shareController = new WebShareController();
        ReflectionTestUtils.setField(shareController, "shareAccess", access);
        CommonFileController[] controllers = {new FileInfoController(), new AdminController(), shareController};
        Object[] proxies = new Object[controllers.length];
        for (int i = 0; i < controllers.length; i++) {
            CommonFileController controller = controllers[i];
            ReflectionTestUtils.setField(controller, CommonFileController.class, "fileInfoService", fileService, null);
            ReflectionTestUtils.setField(controller, CommonFileController.class, "redisComponent", tickets, null);
            ReflectionTestUtils.setField(controller, CommonFileController.class, "shareAccessService", access, null);
            ReflectionTestUtils.setField(controller, CommonFileController.class, "appConfig", config, null);
            AspectJProxyFactory proxy = new AspectJProxyFactory(controller);
            proxy.addAspect(GlobalOperatcionAspect.class);
            proxies[i] = proxy.getProxy();
        }
        mvc = MockMvcBuilders.standaloneSetup(proxies).setControllerAdvice(new AGlobalExceptionHandlerController()).build();
        viewer = session("owner", false);
        admin = session("admin", true);
        SessionShareDto verified = new SessionShareDto();
        verified.setShareId("share");
        verified.setShareUserId("owner");
        verified.setFileId("folder");
        viewer.setAttribute(Constants.SESSION_SHARE_KEY + "share", verified);
    }

    private Object lookupFile(Object[] args) {
        return "owner".equals(args[1]) ? files.get(args[0]) : null;
    }

    private static <T> T lookup(Class<T> type, String methodName, Function<Object[], Object> loader) {
        Object service = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (methodName.equals(method.getName())) {
                return loader.apply(args);
            }
            if (method.getDeclaringClass() == Object.class) {
                if ("toString".equals(method.getName())) return type.getSimpleName();
                if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                return proxy == args[0];
            }
            throw new AssertionError("Unexpected dependency call: " + method);
        });
        return type.cast(service);
    }

    private void addFile(String id, String parent, int folderType, int category, String path) {
        FileInfo file = new FileInfo();
        file.setFileId(id);
        file.setFileName(id + ".jpg");
        file.setUserId("owner");
        file.setDleFlag(2);
        file.setStatus(2);
        file.setFolderType(folderType);
        file.setFileCategory(category);
        file.setFilePid(parent);
        file.setFilePath(path);
        files.put(id, file);
    }

    private void putFile(String relativePath, String content) throws IOException {
        Path target = temp.resolve("file").resolve(relativePath);
        Files.createDirectories(target.getParent());
        Files.write(target, content.getBytes(StandardCharsets.UTF_8));
    }

    private MockHttpSession session(String id, boolean isAdmin) {
        SessionWebUserDto user = new SessionWebUserDto();
        user.setUserId(id);
        user.setIsAdmin(isAdmin);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(Constants.SESSION_KEY, user);
        return session;
    }

    private MockHttpServletResponse fetch(String path, MockHttpSession session) throws Exception {
        return mvc.perform(get(path).session(session)).andReturn().getResponse();
    }

    private int code(String path, MockHttpSession session) throws Exception {
        MockHttpServletResponse response = fetch(path, session);
        if (path.startsWith("/showShare/")) {
            assertEquals(0, response.getContentAsByteArray().length);
            assertTrue(response.getHeader("Cache-Control").contains("no-store"));
            return response.getStatus();
        }
        return json.readTree(response.getContentAsByteArray()).get("code").asInt();
    }

    private String issue(String path, MockHttpSession session) throws Exception {
        JsonNode result = json.readTree(fetch(path, session).getContentAsByteArray());
        assertEquals(200, result.get("code").asInt());
        return result.get("data").asText();
    }

    @Test
    void ticketsAreBoundToIssuerAndRevalidateTheLogicalFile() throws Exception {
        String personal = issue("/file/ts/createDownloadUrl/image", viewer);
        String manager = issue("/admin/createDownloadUrl/owner/image", admin);
        String shared = issue("/showShare/createDownloadUrl/share/image", viewer);
        MockHttpSession bearer = new MockHttpSession();
        assertEquals("image bytes", fetch("/file/download/" + personal, bearer).getContentAsString());
        assertEquals("image bytes", fetch("/admin/download/" + manager, admin).getContentAsString());
        assertEquals("image bytes", fetch("/showShare/download/" + shared, bearer).getContentAsString());
        assertEquals(404, code("/file/download/" + shared, bearer));
        assertEquals(404, code("/file/download/" + manager, bearer));
        assertEquals(404, code("/showShare/download/" + personal, bearer));
        assertEquals(404, code("/admin/download/" + shared, admin));
        assertEquals(404, code("/admin/download/" + manager, viewer));
        String old = "00000000000000000000000000000000000000000000000000";
        redis.data.put(Constants.REDIS_KEY_DOWNLOAD + old, new byte[]{1});
        assertEquals(404, code("/file/download/" + old, bearer));
    }

    @ParameterizedTest
    @ValueSource(strings = {"revoked", "expired", "moved", "recycled", "parent-recycled"})
    void shareChangesDenyNewReadsIncludingAnIssuedTicket(String change) throws Exception {
        String ticket = issue("/showShare/createDownloadUrl/share/image", viewer);
        switch (change) {
            case "revoked": shares.clear(); break;
            case "expired": shares.get("share").setExpireTime(new Date(0)); break;
            case "moved": files.get("nested").setFilePid("0"); break;
            case "recycled": files.get("image").setDleFlag(1); break;
            case "parent-recycled": files.get("nested").setDleFlag(1); break;
            default: throw new AssertionError(change);
        }
        assertEquals(404, code("/showShare/getFile/share/image", viewer));
        assertEquals(404, code("/showShare/cover/share/image", viewer));
        assertEquals(404, code("/showShare/download/" + ticket, new MockHttpSession()));
    }

    @Test
    void originalAndCoverResolveOnlyThroughAuthorizedLogicalFiles() throws Exception {
        assertEquals("image bytes", fetch("/showShare/getFile/share/image", viewer).getContentAsString());
        MockHttpServletResponse thumbnail = fetch("/showShare/cover/share/image", viewer);
        assertEquals("thumbnail bytes", thumbnail.getContentAsString());
        assertTrue(thumbnail.getHeader("Cache-Control").contains("no-store"));
        assertEquals(403, code("/showShare/cover/share/image", new MockHttpSession()));
        assertEquals("thumbnail bytes", fetch("/admin/cover/owner/image", admin).getContentAsString());
        assertEquals(404, code("/admin/cover/owner/image", viewer));
        assertEquals(901, code("/file/cover/image", new MockHttpSession()));
        assertEquals(404, code("/file/cover/image", session("other", false)));
        files.get("image").setDleFlag(1);
        assertEquals("thumbnail bytes", fetch("/file/cover/image", viewer).getContentAsString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/showShare/ts/getVideoInfo/share/", "/showShare/getFile/share/",
            "/file/ts/getVideoInfo/", "/file/getFile/", "/admin/ts/getVideoInfo/owner/", "/admin/getFile/owner/"})
    void playlistUsesTheAuthorizedLogicalIdForEachSegment(String path) throws Exception {
        MockHttpSession session = path.startsWith("/admin") ? admin : viewer;
        for (String logical : new String[]{"video", "copy"}) {
            String manifestPath = path + logical;
            String manifest = fetch(manifestPath, session).getContentAsString();
            String segment = logical + "/segments/original_0000.ts";
            assertTrue(manifest.contains("\n" + segment + "\n"), manifest);
            String segmentPath = URI.create(manifestPath).resolve(segment).getPath();
            assertEquals("segment bytes", fetch(segmentPath, session).getContentAsString());
            assertEquals(404, code(manifestPath + "/segments/other_0000.ts", session));
        }
        if (path.startsWith("/showShare")) {
            files.get("nested").setFilePid("0");
            assertEquals(404, code(path + "copy/segments/original_0000.ts", session));
        }
    }

    /** 使用生产 RedisComponent 生成键并进行 JSON 往返。测试替代 Redis 的存储和时钟。 */
    private static class MemoryRedis extends RedisUtils<Object> {
        private final Map<String, byte[]> data = new HashMap<>();
        private final RedisSerializer<Object> codec = RedisSerializer.json();

        @Override
        public boolean setex(String key, Object value, long seconds) {
            assertEquals(300L, seconds);
            data.put(key, codec.serialize(value));
            return true;
        }

        @Override
        public Object get(String key) {
            byte[] value = data.get(key);
            return value == null ? null : codec.deserialize(value);
        }
    }
}
