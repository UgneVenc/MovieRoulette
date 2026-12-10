package com.ugne.movieroulette.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RoomWebMvcConfig implements WebMvcConfigurer {

    private final RoomOrganizationInterceptor roomOrganizationInterceptor;

    public RoomWebMvcConfig(RoomOrganizationInterceptor roomOrganizationInterceptor) {
        this.roomOrganizationInterceptor = roomOrganizationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(roomOrganizationInterceptor)
                .addPathPatterns("/api/rooms/**");
    }
}
