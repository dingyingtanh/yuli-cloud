package com.ding.controller;

import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.FileShareQuery;
import com.ding.enums.FileDelFlagEnum;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.FileShareMapper;
import com.ding.service.ShareAccessService;
import com.ding.service.impl.FileInfoServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class ShareFolderFlowTest {
    private static final String OWNER = "owner";
    private static final String VIEWER = "viewer";
    private final MockHttpSession session = new MockHttpSession();
    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, FileInfo> files = new LinkedHashMap<>();
    private final List<FileInfo> inserted = new ArrayList<>();
    private MockMvc mvc;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        FileShare share = new FileShare();
        share.setUserId(OWNER);
        share.setFileId("root");
        share.setShareId("share");
        SessionShareDto verified = new SessionShareDto();
        verified.setShareId("share");
        verified.setShareUserId(OWNER);
        verified.setFileId("root");
        session.setAttribute(Constants.SESSION_SHARE_KEY + "share", verified);
        SessionWebUserDto viewer = new SessionWebUserDto();
        viewer.setUserId(VIEWER);
        session.setAttribute(Constants.SESSION_KEY, viewer);

        add(OWNER, "root", "0", FileFolderTypeEnums.FOLDER);
        add(OWNER, "folder", "root", FileFolderTypeEnums.FOLDER);
        add(OWNER, "leaf", "folder", FileFolderTypeEnums.FILE);
        add(OWNER, "hidden", "folder", FileFolderTypeEnums.FILE).setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        add("other", "foreign", "folder", FileFolderTypeEnums.FILE);
        add(OWNER, "outside", "0", FileFolderTypeEnums.FILE);
        add(VIEWER, "destination", "0", FileFolderTypeEnums.FOLDER);

        FileInfoMapper<FileInfo, FileInfoQuery> fileMapper = (FileInfoMapper<FileInfo, FileInfoQuery>)
                Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{FileInfoMapper.class},
                        (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "toString":
                                    return "In-memory mapper";
                                case "selectByFileIdAndUserId":
                                    return files.get(args[1] + "/" + args[0]);
                                case "selectList":
                                    return matching((FileInfoQuery) args[0]);
                                case "selectCount":
                                    return matching((FileInfoQuery) args[0]).size();
                                case "insertBatch":
                                    inserted.addAll((List<FileInfo>) args[0]);
                                    return inserted.size();
                                default:
                                    throw new AssertionError(method.getName());
                            }
                        });
        FileShareMapper<FileShare, FileShareQuery> shares = (FileShareMapper<FileShare, FileShareQuery>)
                Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{FileShareMapper.class},
                        (proxy, method, args) -> {
                            assertEquals("selectByShareId", method.getName());
                            return share.getShareId().equals(args[0]) ? share : null;
                        });
        ShareAccessService access = new ShareAccessService(shares, fileMapper);
        FileInfoServiceImpl service = new FileInfoServiceImpl();
        ReflectionTestUtils.setField(service, "fileInfoMapper", fileMapper);
        ReflectionTestUtils.setField(service, "shareAccess", access);
        WebShareController controller = new WebShareController();
        ReflectionTestUtils.setField(controller, "shareAccess", access);
        ReflectionTestUtils.setField(controller, "fileInfoService", service);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new AGlobalExceptionHandlerController()).build();
    }

    private FileInfo add(String owner, String id, String parent, FileFolderTypeEnums type) {
        FileInfo row = new FileInfo();
        row.setUserId(owner);
        row.setFileId(id);
        row.setFilePid(parent);
        row.setFileName(id);
        row.setFolderType(type.getType());
        row.setDleFlag(FileDelFlagEnum.USING.getFlag());
        if (type == FileFolderTypeEnums.FILE) {
            row.setFilePath("objects/" + id);
        }
        files.put(owner + "/" + id, row);
        return row;
    }

    private List<FileInfo> matching(FileInfoQuery query) {
        return files.values().stream()
                .filter(f -> query.getUserId() == null || query.getUserId().equals(f.getUserId()))
                .filter(f -> query.getFileId() == null || query.getFileId().equals(f.getFileId()))
                .filter(f -> query.getFilePid() == null || query.getFilePid().equals(f.getFilePid()))
                .filter(f -> query.getDleFlag() == null || query.getDleFlag().equals(f.getDleFlag()))
                .filter(f -> query.getFileName() == null || query.getFileName().equals(f.getFileName()))
                .collect(Collectors.toList());
    }

    private JsonNode call(MockHttpServletRequestBuilder request) throws Exception {
        return json.readTree(mvc.perform(request.session(session).param("shareId", "share")).andReturn()
                .getResponse().getContentAsByteArray());
    }

    private JsonNode save(String ids, String destination) throws Exception {
        return call(post("/showShare/saveShare").param("shareFileIds", ids).param("myFolderId", destination));
    }

    @Test
    void navigationAndListingOnlyReturnActiveFilesFromThisShare() throws Exception {
        JsonNode list = call(post("/showShare/loadFileList").param("filePid", "folder"));
        assertEquals(200, list.path("code").asInt());
        JsonNode rows = list.path("data").path("list");
        assertEquals(1, rows.size());
        assertEquals("leaf", rows.get(0).path("fileId").asText());
        JsonNode crumb = call(post("/showShare/getFolderInfo").param("path", "root/folder"));
        assertEquals(200, crumb.path("code").asInt());
        assertEquals("root", crumb.path("data").get(0).path("fileId").asText());
        assertEquals("folder", crumb.path("data").get(1).path("fileId").asText());
    }

    @Test
    void nestedCopyPreservesStructureAndOmitsInvisibleChildren() throws Exception {
        assertEquals(200, save("root", "destination").path("code").asInt());
        assertEquals(3, inserted.size());
        Map<String, FileInfo> copies = inserted.stream().collect(Collectors.toMap(FileInfo::getFileName, f -> f));
        assertEquals("destination", copies.get("root").getFilePid());
        assertEquals(copies.get("root").getFileId(), copies.get("folder").getFilePid());
        assertEquals(copies.get("folder").getFileId(), copies.get("leaf").getFilePid());
        assertEquals("objects/leaf", copies.get("leaf").getFilePath());
        for (FileInfo copy : inserted) {
            assertEquals(VIEWER, copy.getUserId());
            assertNotEquals(copy.getFileName(), copy.getFileId());
        }
        assertEquals("folder", files.get(OWNER + "/leaf").getFilePid());
    }

    @Test
    void mixedSelectionRejectsWholeBatch() throws Exception {
        assertEquals(902, save("leaf,outside", "destination").path("code").asInt());
        assertTrue(inserted.isEmpty());
    }

    @Test
    void destinationMustBeViewersActiveDirectory() throws Exception {
        assertEquals(600, save("leaf", "folder").path("code").asInt());
        files.get(VIEWER + "/destination").setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        assertEquals(600, save("leaf", "destination").path("code").asInt());
        assertTrue(inserted.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"root", "folder"})
    void recyclingPathComponentInvalidatesListingBreadcrumbsAndCopy(String id) throws Exception {
        files.get(OWNER + "/" + id).setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        assertEquals(902, call(post("/showShare/loadFileList").param("filePid", "folder")).path("code").asInt());
        assertEquals(902, call(post("/showShare/getFolderInfo").param("path", "root/folder")).path("code").asInt());
        assertEquals(902, save("leaf", "destination").path("code").asInt());
        assertTrue(inserted.isEmpty());
    }

    @Test
    void missingVerificationBlocksAccessEvenWhenLoggedIn() throws Exception {
        session.removeAttribute(Constants.SESSION_SHARE_KEY + "share");
        assertEquals(903, call(post("/showShare/loadFileList").param("filePid", "0")).path("code").asInt());
        assertEquals(903, call(post("/showShare/getFolderInfo").param("path", "root/folder")).path("code").asInt());
        assertEquals(903, save("leaf", "destination").path("code").asInt());
        assertTrue(inserted.isEmpty());
    }

    @Test
    void copyRequiresAnAccountInAdditionToShareVerification() throws Exception {
        session.removeAttribute(Constants.SESSION_KEY);
        assertEquals(901, save("leaf", "destination").path("code").asInt());
        assertTrue(inserted.isEmpty());
    }
}
