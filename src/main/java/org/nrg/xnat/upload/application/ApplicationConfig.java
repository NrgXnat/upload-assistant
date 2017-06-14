package org.nrg.xnat.upload.application;

import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.nrg.framework.concurrency.LoggingThreadPoolExecutor;
import org.nrg.xnat.upload.net.HttpExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ForkJoinPoolFactoryBean;
import org.springframework.scheduling.concurrent.ThreadPoolExecutorFactoryBean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ThreadFactory;

import static org.nrg.xnat.upload.application.UploadAssistant.getSettings;

@Configuration
@ComponentScan({"org.nrg.dicom.mizer.service.impl", "org.nrg.dcm.edit.mizer", "org.nrg.dicom.dicomedit.mizer"})
public class ApplicationConfig {
    @Bean
    public ThreadPoolExecutorFactoryBean executorService() throws IOException, InvocationTargetException, IllegalAccessException {
        final ThreadPoolExecutorFactoryBean bean = new ThreadPoolExecutorFactoryBean();
        bean.setCorePoolSize(getSettings().getUploadThreads());
        return bean;
    }

    @Bean
    public ForkJoinPoolFactoryBean forkJoinPool() {
        return new ForkJoinPoolFactoryBean();
    }

}
