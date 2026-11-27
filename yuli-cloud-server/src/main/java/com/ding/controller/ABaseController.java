package com.ding.controller;

import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;

import com.ding.enums.ResponseCodeEnum;
import com.ding.utils.CopyTools;
import com.ding.utils.StringTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class ABaseController  {
    private static final Logger logger = LoggerFactory.getLogger(ABaseController.class);
    protected  static  final String STATUS_SUCCESS="success";
    protected  static  final String STATUS_Error="error";

    protected <T> ResponseVo getSuccessResponseVo(T t){
        ResponseVo<T>  responseVo = new ResponseVo<>();
        responseVo.setStatus(STATUS_SUCCESS);

        responseVo.setCode(ResponseCodeEnum.CODE_200.getCode());
        responseVo.setInfo(ResponseCodeEnum.CODE_200.getMsg());
        responseVo.setData(t);
        return responseVo;
    }
    protected <T> ResponseVo getErrorResponseVo(T t) {
        ResponseVo vo = new ResponseVo<>();
        vo.setStatus(STATUS_Error);
        vo.setCode(ResponseCodeEnum.CODE_500.getCode());
        vo.setInfo(ResponseCodeEnum.CODE_500.getMsg());
        vo.setData(t);
        return vo;
    }
    /*
    * 将po类型转换成vo类型
    * */
    protected <S, T> PaginationResultVo<T> convert2PaginationVo(PaginationResultVo<S> result, Class<T> classz){
        PaginationResultVo<T> resultVo = new PaginationResultVo<>();
        resultVo.setList(CopyTools.copyList(result.getList(),classz));
        resultVo.setPageNo(result.getPageNo());
        resultVo.setPageSize(result.getPageSize());
        resultVo.setPageTotal(result.getPageTotal());
        resultVo.setTotalCount(result.getTotalCount());
        return resultVo;
    }
    protected void readFile(HttpServletResponse response ,String filePath){
        if (!StringTools.pathIsOk(filePath)){
            return;
        }
        OutputStream out = null;
        FileInputStream  in =null;
        try {
            File file = new File(filePath);
            if (!file.exists()){
                return;
            }
            in = new FileInputStream(file);
            byte[] buffer = new byte[1024];
            out =response.getOutputStream();
            int len = 0;
            while ((len = in.read(buffer)) != -1){
                out.write(buffer,0,len);
            }
            out.flush();
        } catch (Exception e) {
           logger.error("读取文件异常",e);
        }finally {
            if (out != null){
                try {
                    out.close();
                } catch (IOException e) {
                    logger.error("IO异常",e);
                }
            }
            if (in != null){
                try{
                    in.close();
                } catch (IOException e) {
                    logger.error("IO异常",e);
                }
            }
        }
    }
    /*从session拿对象*/
    protected SessionWebUserDto getUserInfoFromSession(HttpSession session){
        SessionWebUserDto sessionWebUserDto = (SessionWebUserDto) session.getAttribute(Constants.SESSION_KEY);
        return sessionWebUserDto;
    }
    protected SessionShareDto getSessionShareFromSession(HttpSession session, String shareId){
        SessionShareDto sessionShareDto = (SessionShareDto) session.getAttribute(Constants.SESSION_SHARE_KEY+shareId);
        return sessionShareDto;
    }
}
