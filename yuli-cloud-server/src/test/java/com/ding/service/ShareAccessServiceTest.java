package com.ding.service;

import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.FileShareQuery;
import com.ding.enums.FileDelFlagEnum;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.exception.BusinessException;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.FileShareMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShareAccessServiceTest {
    private static final String OWNER = "owner";
    private final FileShare share = new FileShare();
    private final SessionShareDto session = new SessionShareDto();
    private final Map<String, FileShare> shares = new HashMap<>();
    private final Map<String, FileInfo> files = new HashMap<>();
    private ShareAccessService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void createShareTree() {
        share.setShareId("share");
        share.setUserId(OWNER);
        share.setFileId("root");
        shares.put(share.getShareId(), share);
        session.setShareId(share.getShareId());
        session.setShareUserId(OWNER);
        session.setFileId(share.getFileId());
        addFile("root", "0", FileFolderTypeEnums.FOLDER);
        addFile("folder", "root", FileFolderTypeEnums.FOLDER);
        addFile("leaf", "folder", FileFolderTypeEnums.FILE);

        FileShareMapper<FileShare, FileShareQuery> shareMapper = (FileShareMapper<FileShare, FileShareQuery>)
                Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{FileShareMapper.class},
                        (proxy, method, args) -> {
                            assertEquals("selectByShareId", method.getName());
                            return shares.get(args[0]);
                        });
        FileInfoMapper<FileInfo, FileInfoQuery> fileMapper = (FileInfoMapper<FileInfo, FileInfoQuery>)
                Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{FileInfoMapper.class},
                        (proxy, method, args) -> {
                            assertEquals("selectByFileIdAndUserId", method.getName());
                            assertEquals(OWNER, args[1]);
                            return files.get(args[0]);
                        });
        service = new ShareAccessService(shareMapper, fileMapper);
    }

    private void addFile(String id, String parent, FileFolderTypeEnums type) {
        FileInfo file = new FileInfo();
        file.setFileId(id);
        file.setFilePid(parent);
        file.setUserId(OWNER);
        file.setFolderType(type.getType());
        file.setDleFlag(FileDelFlagEnum.USING.getFlag());
        files.put(id, file);
    }

    @Test
    void verifiedVisitorCanReadShareRootAndNestedFile() throws BusinessException {
        FileShare verified = service.requireVerifiedShare("share", session);
        assertSame(share, verified);
        assertSame(files.get("root"), service.requireFile(verified, "root"));
        assertSame(files.get("leaf"), service.requireFile(verified, "leaf"));
    }

    @Test
    void fileItselfCanBeAShareRoot() throws BusinessException {
        share.setFileId("leaf");
        assertSame(share, service.requireActiveShare("share"));
        assertSame(files.get("leaf"), service.requireFile(share, "leaf"));
        assertThrows(BusinessException.class, () -> service.requireFile(share, "folder"));
    }

    @Test
    void rejectsSessionWithoutVerification() {
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"share", "owner", "root"})
    void rejectsSessionsBoundToDifferentShareOwnerOrRoot(String binding) {
        if ("share".equals(binding)) {
            session.setShareId("previous-share");
        } else if ("owner".equals(binding)) {
            session.setShareUserId("previous-owner");
        } else {
            session.setFileId("previous-root");
        }
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", session));
    }

    @Test
    void revocationTakesEffectForPreviouslyVerifiedVisitor() throws BusinessException {
        service.requireVerifiedShare("share", session);
        shares.remove("share");
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", session));
    }

    @Test
    void expirationTakesEffectForPreviouslyVerifiedVisitor() throws BusinessException {
        service.requireVerifiedShare("share", session);
        share.setExpireTime(new Date(0));
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", session));
    }

    @Test
    void recycledShareRootInvalidatesVerifiedSession() {
        files.get("root").setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", session));
    }

    @Test
    void recycledParentAboveShareRootInvalidatesTheShare() {
        addFile("parent", "0", FileFolderTypeEnums.FOLDER);
        files.get("root").setFilePid("parent");
        files.get("parent").setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        assertThrows(BusinessException.class, () -> service.requireVerifiedShare("share", session));
    }

    @ParameterizedTest
    @ValueSource(strings = {"folder", "leaf"})
    void rejectsRecycledPathComponent(String fileId) {
        files.get(fileId).setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }

    @Test
    void movingFolderOutOfShareRevokesAccessToDescendants() throws BusinessException {
        service.requireFile(share, "leaf");
        files.get("folder").setFilePid("0");
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }

    @Test
    void rejectsMissingParent() {
        files.remove("folder");
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }

    @Test
    void rejectsFileRecordedAsParent() {
        files.get("folder").setFolderType(FileFolderTypeEnums.FILE.getType());
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"leaf", "folder"})
    void rejectsOwnerMismatch(String fileId) {
        files.get(fileId).setUserId("another-owner");
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }

    @Test
    @Timeout(2)
    void rejectsCyclicParentChain() {
        addFile("second-folder", "folder", FileFolderTypeEnums.FOLDER);
        files.get("folder").setFilePid("second-folder");
        assertThrows(BusinessException.class, () -> service.requireFile(share, "leaf"));
    }
}
