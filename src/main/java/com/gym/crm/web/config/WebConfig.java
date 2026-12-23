package com.gym.crm.web.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gym.crm.web.auth.BasicAuthInterceptor;
import com.gym.crm.web.logging.RestLoggingInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;
import java.util.Objects;

@Configuration
@EnableWebMvc
@ComponentScan(basePackages = "com.gym.crm.web")
public class WebConfig implements WebMvcConfigurer {

    private final RestLoggingInterceptor restLoggingInterceptor;
    private final BasicAuthInterceptor basicAuthInterceptor;

    public WebConfig(RestLoggingInterceptor restLoggingInterceptor,
                     BasicAuthInterceptor basicAuthInterceptor) {
        this.restLoggingInterceptor = Objects.requireNonNull(restLoggingInterceptor,
                "restLoggingInterceptor must not be null");
        this.basicAuthInterceptor = Objects.requireNonNull(basicAuthInterceptor,
                "basicAuthInterceptor must not be null");
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter jacksonConverter) {
                jacksonConverter.setObjectMapper(objectMapper());
            }
        }
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(restLoggingInterceptor)
                .addPathPatterns("/api/**");
        registry.addInterceptor(basicAuthInterceptor)
                .addPathPatterns("/api/**");
    }
}