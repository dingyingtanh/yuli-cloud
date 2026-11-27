package com.ding.componet;

import com.ding.entity.constants.Constants;
import com.ding.entity.dto.DownloadFileDto;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.entity.dto.UserSpaceDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.Info;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.InfoQuery;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.InfoMapper;
import com.ding.utils.StringTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.CrossOrigin;

import javax.annotation.Resource;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@Configuration("redisComponent")

public class RedisComponent {
    private static final Logger log = LoggerFactory.getLogger(RedisComponent.class);
    @Resource
    private RedisUtils redisUtils;
    @Resource
    private FileInfoMapper<FileInfo, FileInfoQuery> fileInfoMapper;
    @Resource
    private InfoMapper<Info, InfoQuery> infoMapper;
    /*获取系统设置*/
    public SysSettingsDto getSysSettingDto() {
        SysSettingsDto sysSettingsDto = (SysSettingsDto) redisUtils.get(Constants.REDIS_KEY_SYS_SETTING);
        if (null ==sysSettingsDto){
            sysSettingsDto = new SysSettingsDto();
            redisUtils.set(Constants.REDIS_KEY_SYS_SETTING, sysSettingsDto);
        }
        return sysSettingsDto;
    }
    /*保存系统设置*/
    public void saveSysSettingsDto(SysSettingsDto sysSettingsDto) {
        redisUtils.set(Constants.REDIS_KEY_SYS_SETTING,sysSettingsDto);
    }
    /*
     * 设置Redis的一个值的key和value并设置失效时间time
     * */
    public void saveUserSpaceDto(String userId, UserSpaceDto userSpaceDto) {
        redisUtils.setex(Constants.REDIS_KEY_USER_SPACE_USE+userId,userSpaceDto,Constants.REDIS_KEY_EXPIRES_DAY);
    }
    public UserSpaceDto resetUserSpaceUse(String userId) {
        UserSpaceDto userSpaceDto = new UserSpaceDto();
        Long  useSpace = this.fileInfoMapper.selectUseSpace(userId);
        userSpaceDto.setUserSpace(useSpace);
        Info info = this.infoMapper.selectByUserId(userId);
        userSpaceDto.setTotalSpace(info.getTotalSpace());
        redisUtils.setex(Constants.REDIS_KEY_USER_SPACE_USE+userId,userSpaceDto,Constants.REDIS_KEY_EXPIRES_DAY);
        return userSpaceDto;
    }
    /*
    * 从Redis拿用户百度网盘空间大小
    * */
    public UserSpaceDto  getUserSpaceUse(String userId) {
        UserSpaceDto userSpaceDto = (UserSpaceDto) redisUtils.get(Constants.REDIS_KEY_USER_SPACE_USE+userId);
        if (userSpaceDto == null){
            userSpaceDto = new UserSpaceDto();
            // 查询当前用户已经上传文件大小
            Long userSpace = fileInfoMapper.selectUseSpace(userId);
            userSpaceDto.setUserSpace(userSpace);
            userSpaceDto.setTotalSpace(getSysSettingDto().getUserInitUseSpace()*Constants.MB);
            saveUserSpaceDto(userId,userSpaceDto);
        }
        return userSpaceDto;
    }
    //临时保存文件
    public void saveFileTempSize(String userId,String fileId,Long fileSize) {
        Long currentSize = getFileTempSize(userId,fileId);
        redisUtils.setex(Constants.REDIS_KEY_USER_FILE_TEMP_SIZE+userId+fileId,currentSize+fileSize,Constants.REDIS_KEY_EXPIRES_HOUR);

    }
//    获取临时文件大小
    public Long getFileTempSize(String userId ,String fileId ) {
        Long currentSize = getFileSizeFroRedis(Constants.REDIS_KEY_USER_FILE_TEMP_SIZE+userId+fileId);
        return currentSize;
    }
    private Long getFileSizeFroRedis(String key){
        Object sizeObj = redisUtils.get(key);
        if (sizeObj == null){
            return 0L;
        }
//        instanceof用于在运行时判断一个对象是否是某个类或接口的实例
//        首先检查sizeObj是否是Integer类型的实例。如果是，则将其转换为Integer类型，然后调用longValue()方法将其转换为Long类型并返回。
//        如果sizeObj不是Integer类型的实例，则检查它是否是Long类型的实例。如果是，则直接将其转换为Long类型并返回。
        if (sizeObj instanceof Integer){
            return ((Integer)sizeObj).longValue();
        }else if (sizeObj instanceof Long){
            return (Long)sizeObj;
        }
        return 0L;
    }
    /** 新版本按用途隔离，旧键在原有效期结束时自然回收。 */
    public boolean saveDownloadCode(String code, DownloadFileDto ticket) {
        String key = downloadKey(ticket.getScope(), code);
        return redisUtils.setex(key, ticket, Constants.REDIS_KEY_EXPIRES_FIVE_MIN);
    }

    public DownloadFileDto getDownloadCode(DownloadFileDto.Scope scope, String code) {
        if (code == null || !code.matches("[0-9]{50}")) {
            return null;
        }
        return (DownloadFileDto) redisUtils.get(downloadKey(scope, code));
    }

    private String downloadKey(DownloadFileDto.Scope scope, String code) {
        return Constants.REDIS_KEY_DOWNLOAD + "v2:" + scope.name() + ":" + code;
    }
}
