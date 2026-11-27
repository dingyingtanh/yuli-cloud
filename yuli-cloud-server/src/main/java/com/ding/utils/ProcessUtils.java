package com.ding.utils;

import com.ding.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;


/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public class ProcessUtils {
    public static final Logger logger = LoggerFactory.getLogger(ProcessUtils.class);
    public static String executeCommand(String cmd, Boolean outprintLog) throws BusinessException {
        if (StringTools.isEmpty(cmd)){
            logger.error("--- 指令执行失败,因为要执行FFmpeg执行为空! ---");
            return null;
        }
        /**这行代码通过调用 Runtime.getRuntime() 方法获取了与当前 Java 应用程序相关联的运行时对象 runtime。*/
        Runtime runtime = Runtime.getRuntime();
        /**在 Java 中，Process类用于表示一个由 Java 程序启动的系统进程（例如执行外部命令时启动的进程）。*/
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(cmd);
            //执行ffmpeg命令
            //取出输出流和错误流的信息
            //注意，必须要取出ffmpeg在执行命令过程中产生的输出信息，如果不取的话当输出流信息填满jvm存储输出流信息的缓冲区时，线程就会阻塞住
            PrintStream errorStream = new PrintStream(process.getErrorStream());
            PrintStream inputStream = new PrintStream(process.getInputStream());
            errorStream.start();
            inputStream.start();
            //等待ffmpeg命令执行完
            process.waitFor();
            // 获取执行结果字符串
            String result = errorStream.stringBuilder.append(inputStream.stringBuilder+"\n").toString();
            //输出执行的命令信息
            if (outprintLog){
                logger.info("执行命令:{},已执行完毕，执行结果:{}",cmd,result);
            }else {
                logger.info("执行命令:{},已执行完毕",cmd);
            }
            return result;
        }catch (Exception e){
            e.printStackTrace();
            throw new BusinessException("视频转换失败");
        }finally {
            if(null != process){
                    ProcessKiller ffmpegKiller = new ProcessKiller(process);
                runtime.addShutdownHook(ffmpegKiller);
            }
        }
    }
    /**
     * 在程序退出前结束已有的FFmpeg进程
     * */
     private static class ProcessKiller extends Thread{
         private Process process;
         public ProcessKiller(Process process){
             this.process = process;
         }
         public void run(){
             this.process.destroy();
         }
    }
    /**
     *用于取出ffmpeg线程执行过程中产生的各种输出和错误的信息
     * */
    static class PrintStream extends Thread{

        InputStream inputStream = null;
        /*
        * BufferedReader是 Java 中的一个缓冲字符输入流，它可以提高读取文本的效率。
        * 通常用于从文件、网络连接或其他字符输入流中读取文本数据。
        * */
        BufferedReader bufferedReader = null;
        StringBuilder stringBuilder = new StringBuilder();
        public PrintStream(InputStream inputStream) {
            this.inputStream = inputStream;
        }

        @Override
        public void run() {
            try {
                if (null == inputStream){
                    return;
                }
                bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
                String line = null;
                while ((line = bufferedReader.readLine())!=null){
                    stringBuilder.append(line);
                }
            } catch (Exception e) {
                logger.error("读取输入流错了！错误信息："+e.getMessage());
            }finally {
                try {
                    if (null != bufferedReader){
                        bufferedReader.close();
                    }
                    if (null!=inputStream){
                        inputStream.close();
                    }
                } catch (IOException e) {
                    logger.error("调用PrintStream读取输出流后，关闭流时出错！");
                }

            }
        }
    }
}
