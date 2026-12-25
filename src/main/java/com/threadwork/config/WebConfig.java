package com.threadwork.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
/** Web settings. Pictures at /uploads/** are served by UploadsController, wherever they are kept. */
@Configuration
public class WebConfig implements WebMvcConfigurer {}
