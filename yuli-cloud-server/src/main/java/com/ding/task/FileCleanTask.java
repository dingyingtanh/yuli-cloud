package com.ding.task;

import com.ding.entity.po.FileInfo;
import com.ding.entity.query.FileInfoQuery;
import com.ding.enums.FileDelFlagEnum;
import com.ding.service.FileInfoService;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
//定义一个定时去清除回收站的文件
@Configuration
public class FileCleanTask {
    @Resource
    private FileInfoService fileInfoService;

    @Scheduled(fixedDelay = 1000*60*3)
    public void execute(){
        FileInfoQuery fileInfoQuery = new FileInfoQuery();
        fileInfoQuery.setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        fileInfoQuery.setQueryExpire(true);
        List<FileInfo> fileInfoList = fileInfoService.findListByParam(fileInfoQuery);
        Map<String,List<FileInfo>> fileInfoMap = fileInfoList.stream().collect(Collectors.groupingBy(FileInfo::getUserId));
        for (Map.Entry<String,List<FileInfo>> entry : fileInfoMap.entrySet()) {
            List<String> fileIds = entry.getValue().stream().map(p->p.getFileId()).collect(Collectors.toList());
            fileInfoService.delFileBatch(entry.getKey(),String.join(",",fileIds),false);
        }
    }
}
