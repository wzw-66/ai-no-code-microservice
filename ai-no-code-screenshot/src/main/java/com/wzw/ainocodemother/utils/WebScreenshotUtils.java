package com.wzw.ainocodemother.utils;

import cn.hutool.core.img.ImgUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.wzw.ainocodemother.exception.BusinessException;
import com.wzw.ainocodemother.exception.ErrorCode;
import io.github.bonigarcia.wdm.WebDriverManager;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.Duration;

@Slf4j
@Component
public class WebScreenshotUtils {

    private static WebDriver webDriver;
    
    private static volatile boolean chromeEnabled = true;

    @Value("${chrome.version:}")
    private String chromeVersion;
    
    @Value("${chrome.enabled:true}")
    private void setChromeEnabled(boolean enabled) {
        chromeEnabled = enabled;
    }

    @PostConstruct
    public void init() {
        if (!chromeEnabled) {
            log.info("Chrome 截图功能已禁用");
            return;
        }
        
        try {
            final int DEFAULT_WIDTH = 1600;
            final int DEFAULT_HEIGHT = 900;
            webDriver = initChromeDriver(DEFAULT_WIDTH, DEFAULT_HEIGHT, chromeVersion);
            log.info("Chrome 浏览器初始化成功");
        } catch (Exception e) {
            log.error("Chrome 浏览器初始化失败，截图功能将不可用，但应用会继续启动", e);
            webDriver = null;
        }
    }

    @PreDestroy
    public void destroy() {
        if (webDriver != null) {
            webDriver.quit();
            log.info("Chrome 浏览器已关闭");
        }
    }

    /**
     * 生成网页截图
     *
     * @param webUrl 网页URL
     * @return 截图压缩文件路径
     */
    public static String saveWebPageScreenshot(String webUrl) {
        if (!chromeEnabled) {
            log.warn("Chrome 截图功能已禁用");
            return null;
        }
        
        if (webDriver == null) {
            log.warn("Chrome 浏览器未初始化");
            return null;
        }
        
        //非空校验
        if (StrUtil.isBlank(webUrl)) {
            log.error("网页截图失败，网页URL不能为空");
            return null;
        }

        // 如果是本地文件路径，转换为 file 协议
        if (!webUrl.startsWith("http") && !webUrl.startsWith("file:")) {
            File file = new File(webUrl);
            if (file.exists()) {
                webUrl = file.toURI().toString();
            }
        }

        try{
            //创建临时目录
            String rootPath = System.getProperty("user.dir")
                    + "/tmp/screenshots/"
                    + IdUtil.getSnowflakeNextIdStr();
            FileUtil.mkdir(rootPath);
            final String IMAGE_SUFFIX = ".png";
            String imageSavePath = rootPath +
                    File.separator +
                    RandomUtil.randomString(5) +
                    IMAGE_SUFFIX;
            //访问网页
            webDriver.get(webUrl);
            //等待网页加载
            waitForPageLoad(webDriver);
            //截图
            byte[] screenshotBytes = ((TakesScreenshot)webDriver).getScreenshotAs(OutputType.BYTES);
            // 保存原始图片
            FileUtil.writeBytes(screenshotBytes, imageSavePath);
            log.info("原始截图保存成功：{}", imageSavePath);
            //压缩图片
            final String COMPRESS_SUFFIX = "_compressed.jpg" ;
            String compressedImagePath = rootPath +
                    File.separator +
                    RandomUtil.randomString(5) +
                    COMPRESS_SUFFIX;
            compressImage(imageSavePath, compressedImagePath);
            log.info("压缩截图保存成功：{}", compressedImagePath);
            //删除原始图片
            FileUtil.del(imageSavePath);
            return compressedImagePath;
        }catch (Exception e){
            log.error("网页截图失败", e);
            return null;
        }
    }


    /**
     * 初始化 Chrome 浏览器驱动
     */
    private static WebDriver initChromeDriver(int width, int height, String chromeVersion) {
        try {
            log.info("正在设置 ChromeDriver，Chrome版本: {}", chromeVersion);
            
            WebDriverManager webDriverManager = WebDriverManager.chromedriver();
            
            // 如果配置了版本，就使用指定版本
            if (StrUtil.isNotBlank(chromeVersion)) {
                log.info("使用指定的 ChromeDriver 版本: {}", chromeVersion);
                webDriverManager.driverVersion(chromeVersion);
            }
            
            webDriverManager.setup();
            
            log.info("ChromeDriver 已准备就绪");
            
            // 配置 Chrome 选项
            ChromeOptions options = new ChromeOptions();
            // 无头模式
            options.addArguments("--headless=new");
            // 禁用GPU（在某些环境下避免问题）
            options.addArguments("--disable-gpu");
            // 禁用沙盒模式（Docker环境需要）
            options.addArguments("--no-sandbox");
            // 禁用开发者shm使用
            options.addArguments("--disable-dev-shm-usage");
            // 设置窗口大小
            options.addArguments(String.format("--window-size=%d,%d", width, height));
            // 禁用扩展
            options.addArguments("--disable-extensions");
            // 设置用户代理
            options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            // 允许文件访问
            options.addArguments("--allow-file-access-from-files");
            // 禁用 Web 安全策略（解决跨域问题）
            options.addArguments("--disable-web-security");
            // 禁用日志
            options.addArguments("--log-level=3");
            // 创建驱动
            WebDriver driver = new ChromeDriver(options);
            // 设置页面加载超时
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
            // 设置隐式等待
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            return driver;
        } catch (Exception e) {
            log.error("初始化 Chrome 浏览器失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "初始化 Chrome 浏览器失败，请检查是否安装了 Chrome 浏览器");
        }
    }

    /**
     * 保存图片到指定路径
     *
     * @param imageBytes 图片字节数组
     * @param imagePath  图片保存路径
     */
    private static void saveImage(byte[] imageBytes, String imagePath) {
        try {
            FileUtil.writeBytes(imageBytes, imagePath);
        } catch (Exception e) {
            log.error("保存图片失败：{}", imagePath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "保存图片失败");
        }
    }

    /**
     * 压缩图片质量
     *
     * @param originImagePath
     * @param compressedImagePath
     */
    private static void compressImage(String originImagePath, String compressedImagePath) {
        //压缩图片质量
        final float COMPRESS_QUALITY = 0.3f;
        try {
            ImgUtil.compress(
                    FileUtil.file(originImagePath),
                    FileUtil.file(compressedImagePath),
                    COMPRESS_QUALITY
            );
        } catch (Exception e) {
            log.error("压缩图片失败：{} -> {}", originImagePath, compressedImagePath, e);
        }
    }

    /**
     * 等待页面加载完成（截图时需要等待页面加载完成）
     *
     * @param webDriver
     */
    private static void waitForPageLoad(WebDriver webDriver) {
        // 创建等待页面加载对象
        try {
            WebDriverWait wait = new WebDriverWait(webDriver, Duration.ofSeconds(10));
            // 等待页面加载完成
            wait.until(driver -> ((JavascriptExecutor) driver).
                    executeScript("return document.readyState").
                    equals("complete"));
            //额外等待一段时间，确保动态内容加载完成
            Thread.sleep(3000);
            log.info("页面加载完成");
        } catch (Exception e) {
            log.error("等待页面加载完成失败", e);
        }

    }


}
