package com.wychmod.stress;

import com.wychmod.EngineApplication;
import com.wychmod.service.common.FileService;
import com.wychmod.util.FileUtil;
import jakarta.annotation.Resource;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

/**
 * @description: 文件测试类
 * @author: wychmod
 * @date: 2024-10-27
 */
@SpringBootTest(classes = EngineApplication.class)
@RunWith(SpringRunner.class)
public class FileTest {

    @Resource
    private FileService fileService;

    @Test
    public void testTempFileApi(){
        String testFileUrl = System.getenv().getOrDefault("MINIO_TEST_FILE_URL", "http://127.0.0.1:9000/bucket/example.json");
        String tempAccessFileUrl = fileService.getTempAccessFileUrl(testFileUrl);
        System.out.println(tempAccessFileUrl);
    }

    @Test
    public void testUpload(){
        String testJmxUrl = System.getenv().getOrDefault("MINIO_TEST_JMX_URL", "http://127.0.0.1:9000/bucket/example.jmx");
        String readRemoteUrl = FileUtil.readRemoteUrl(testJmxUrl);
        System.out.println(readRemoteUrl);
    }
}
