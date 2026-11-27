package com.ding.utils;

import com.ding.exception.BusinessException;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*生成缩略图*/
public class ScaleFiler {
    private static Logger logger = LoggerFactory.getLogger(ScaleFiler.class);
    /*生成视频缩略图*/
    public static void createCover4Video(File sourceFile,Integer width, File tergetFile){
        try {
//            String cmd = "D:\\ffmpeg\\bin\\ffmpeg -i %s -y  -vframes 1 -vf scale=%d:%d/a %s";
//            String cmd = "D:\\Encode\\ffmpeg -i %s -y  -vframes 1 -vf scale=%d:%d/a %s";
            String cmd = "ffmpeg -i %s -y  -vframes 1 -vf scale=%d:%d/a %s";

            ProcessUtils.executeCommand(String.format(cmd,sourceFile.getAbsoluteFile(),width,width,tergetFile.getAbsoluteFile()),false);
        } catch (Exception e) {
            logger.error("生成视频封面失败",e);
        }
    }
    /*生成图片缩略图*/
    public static Boolean createThumbnailWidthFFmpeg(File file, int thumbnailWidth,File targetFile, Boolean delSource){
        try {
            BufferedImage src = ImageIO.read(file);
            //thumbnailWidth 缩略图的宽度 thumbnailHeight 缩略图的高度
            int sorceW = src.getWidth();
            int sorceH = src.getHeight();
            //小于 指定高度不压缩
            if (sorceW<=thumbnailWidth){
                return false;
            }
            compressImage(file,thumbnailWidth,targetFile,delSource);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    public static void compressImage(File sourceFile, Integer width, File targetFile, Boolean delSource)  {
        try {
//            String cmd ="D:\\ffmpeg\\bin\\ffmpeg -i %s -vf scale=%d:-1 %s -y";
//            String cmd ="D:\\Encode\\ffmpeg -i %s -vf scale=%d:-1 %s -y";
            String cmd ="ffmpeg -i %s -vf scale=%d:-1 %s -y";
            ProcessUtils.executeCommand(String.format(cmd,sourceFile.getAbsoluteFile(), width,targetFile.getAbsoluteFile()),false);
            if (delSource){
                FileUtils.forceDelete(sourceFile);
            }
        } catch (Exception e) {
           logger.error("压缩图片失败");
        }
    }
}
