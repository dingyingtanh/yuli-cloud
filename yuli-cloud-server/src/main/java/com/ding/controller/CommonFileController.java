package com.ding.controller;

import com.ding.componet.RedisComponent;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.DownloadFileDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.vo.FolderVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.enums.FileCategoryEnums;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import com.ding.service.FileInfoService;
import com.ding.service.ShareAccessService;
import com.ding.utils.CopyTools;
import com.ding.utils.StringTools;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.List;
import java.util.regex.Pattern;

public class CommonFileController extends ABaseController {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern SEGMENT = Pattern.compile("[A-Za-z0-9_-]+_[0-9]+\\.ts");
    private static final Pattern LOGICAL_ID = Pattern.compile("[A-Za-z0-9_-]+");

    @Resource
    private AppConfig appConfig;
    @Resource
    private FileInfoService fileInfoService;
    @Resource
    private RedisComponent redisComponent;
    @Resource
    private ShareAccessService shareAccessService;

    protected ResponseVo getFolderInfo(String path, String userId) {
        FileInfoQuery query = new FileInfoQuery();
        query.setUserId(userId);
        query.setFolderType(FileFolderTypeEnums.FOLDER.getType());
        query.setFileIdArray(path.split("/"));
        return getSuccessResponseVo(CopyTools.copyList(fileInfoService.findListByParam(query), FolderVo.class));
    }

    protected FileInfo findFile(String userId, String fileId) throws BusinessException {
        FileInfo file = fileInfoService.getFileInfoByFileIdAndUserId(fileId, userId);
        requireRegularFile(file);
        return file;
    }

    private void requireRegularFile(FileInfo file) throws BusinessException {
        if (file == null || !FileFolderTypeEnums.FILE.getType().equals(file.getFolderType())) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
    }

    /** 分享调用方先校验资源归属。个人和管理入口通过各自的权限查到逻辑文件。 */
    protected void writePreview(HttpServletResponse response, FileInfo file) throws BusinessException, IOException {
        requireRegularFile(file);
        if (FileCategoryEnums.VIDEO.getCategory().equals(file.getFileCategory())) {
            List<String> lines = readPlaylist(file);
            StringBuilder playlist = new StringBuilder();
            for (String line : lines) {
                if (SEGMENT.matcher(line).matches()) {
                    // 同一物理视频可被秒传或转存为不同的逻辑文件。
                    playlist.append(file.getFileId()).append("/segments/");
                }
                playlist.append(line).append('\n');
            }
            prepareResponse(response, "application/vnd.apple.mpegurl");
            response.getOutputStream().write(playlist.toString().getBytes(StandardCharsets.UTF_8));
        } else {
            Path path = storedFile(file.getFilePath());
            prepareResponse(response, mediaType(path));
            Files.copy(path, response.getOutputStream());
        }
    }

    protected void writeCover(HttpServletResponse response, FileInfo file) throws BusinessException, IOException {
        requireRegularFile(file);
        Path path = storedFile(file.getFileCover());
        prepareResponse(response, mediaType(path));
        Files.copy(path, response.getOutputStream());
    }

    protected void writeVideoSegment(HttpServletResponse response, FileInfo file, String segmentName)
            throws BusinessException, IOException {
        requireRegularFile(file);
        if (segmentName == null || !SEGMENT.matcher(segmentName).matches() || !readPlaylist(file).contains(segmentName)) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
        Path path = storedFile(videoDirectory(file) + "/" + segmentName);
        prepareResponse(response, "video/mp2t");
        Files.copy(path, response.getOutputStream());
    }

    private String videoDirectory(FileInfo file) throws BusinessException {
        if (!FileCategoryEnums.VIDEO.getCategory().equals(file.getFileCategory()) || StringTools.isEmpty(file.getFilePath())
                || file.getFileId() == null || !LOGICAL_ID.matcher(file.getFileId()).matches()) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
        return StringTools.getFileNameNoSuffix(file.getFilePath());
    }

    /** FFmpeg 生成的本地媒体清单只含标记和 TS 文件名，拒绝包含外部资源引用的清单。 */
    private List<String> readPlaylist(FileInfo file) throws BusinessException, IOException {
        Path manifest = storedFile(videoDirectory(file) + "/" + Constants.M3UB_NAME);
        List<String> lines = Files.readAllLines(manifest, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !"#EXTM3U".equals(lines.get(0))) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
        for (String line : lines) {
            if (line.isEmpty() || SEGMENT.matcher(line).matches()) {
                continue;
            }
            if (!line.startsWith("#") || line.contains("URI=") || line.startsWith("#EXT-X-STREAM-INF")) {
                throw new BusinessException(ResponseCodeEnum.CODE_404);
            }
        }
        return lines;
    }

    /** 数据库记录中的相对路径也必须解析为文件存储根目录内的常规文件。 */
    private Path storedFile(String relative) throws BusinessException, IOException {
        if (StringTools.isEmpty(relative)) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
        try {
            Path root = Paths.get(appConfig.getProjectFolder() + Constants.FILE_FOLDER_FILE).toAbsolutePath().normalize();
            Path subpath = Paths.get(relative);
            if (subpath.getRoot() != null || !subpath.normalize().equals(subpath)) {
                throw new BusinessException(ResponseCodeEnum.CODE_404);
            }
            Path path = root;
            for (Path component : subpath) {
                if ("..".equals(component.toString())) {
                    throw new BusinessException(ResponseCodeEnum.CODE_404);
                }
                path = path.resolve(component);
                BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                // Windows 上的目录联接也是重解析点，不能通过它访问其他文件。
                if (attrs.isSymbolicLink() || attrs.isOther()) {
                    throw new BusinessException(ResponseCodeEnum.CODE_404);
                }
            }
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                throw new BusinessException(ResponseCodeEnum.CODE_404);
            }
            return path;
        } catch (InvalidPathException | NoSuchFileException e) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
    }

    private String mediaType(Path path) {
        MediaType type = MediaTypeFactory.getMediaType(path.getFileName().toString())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return type.toString();
    }

    private void prepareResponse(HttpServletResponse response, String type) {
        response.setHeader("Cache-Control", "private, no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Security-Policy", "sandbox; default-src 'none'");
        response.setContentType(type);
    }

    protected ResponseVo issueDownload(FileInfo file, DownloadFileDto.Scope scope, String shareId)
            throws BusinessException {
        requireRegularFile(file);
        DownloadFileDto ticket = new DownloadFileDto();
        ticket.setScope(scope);
        ticket.setFileId(file.getFileId());
        ticket.setUserId(file.getUserId());
        ticket.setShareId(shareId);
        StringBuilder code = new StringBuilder(Constants.LENGTH_50);
        for (int i = 0; i < Constants.LENGTH_50; i++) {
            code.append(RANDOM.nextInt(10));
        }
        if (!redisComponent.saveDownloadCode(code.toString(), ticket)) {
            throw new BusinessException(ResponseCodeEnum.CODE_500);
        }
        return getSuccessResponseVo(code.toString());
    }

    /** 分享票保留短期持码下载语义，读取字节前重新检查当前分享记录及目录归属。 */
    protected void redeemDownload(HttpServletResponse response, HttpServletRequest request, String code,
                                  DownloadFileDto.Scope scope) throws IOException, BusinessException {
        DownloadFileDto ticket = redisComponent.getDownloadCode(scope, code);
        if (ticket == null || ticket.getScope() != scope || StringTools.isEmpty(ticket.getFileId())
                || StringTools.isEmpty(ticket.getUserId())) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
        FileInfo file;
        if (scope == DownloadFileDto.Scope.SHARE) {
            if (StringTools.isEmpty(ticket.getShareId())) {
                throw new BusinessException(ResponseCodeEnum.CODE_902);
            }
            FileShare share = shareAccessService.requireActiveShare(ticket.getShareId());
            if (!ticket.getUserId().equals(share.getUserId())) {
                throw new BusinessException(ResponseCodeEnum.CODE_902);
            }
            file = shareAccessService.requireFile(share, ticket.getFileId());
            requireRegularFile(file);
        } else {
            file = findFile(ticket.getUserId(), ticket.getFileId());
        }
        Path path = storedFile(file.getFilePath());
        prepareResponse(response, "application/octet-stream");
        String disposition = ContentDisposition.attachment().filename(file.getFileName(), StandardCharsets.UTF_8)
                .build().toString();
        response.setHeader("Content-Disposition", disposition);
        Files.copy(path, response.getOutputStream());
    }
}
