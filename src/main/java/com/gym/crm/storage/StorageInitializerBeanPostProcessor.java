package com.gym.crm.storage;

import org.springframework.lang.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ResourceLoaderAware;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Slf4j
@Component
public class StorageInitializerBeanPostProcessor implements BeanPostProcessor, ResourceLoaderAware {

    private String initFilePath;
    private ResourceLoader resourceLoader;
    private StorageDataReader dataReader = new StorageDataReader();

    @Value("${storage.init.file.path}")
    public void setInitFilePath(String initFilePath) {
        this.initFilePath = initFilePath;
    }

    @Override
    public void setResourceLoader(@NonNull ResourceLoader resourceLoader) {
        this.resourceLoader = Objects.requireNonNull(resourceLoader, "resourceLoader must not be null");
    }

    public void setDataReader(StorageDataReader dataReader) {
        this.dataReader = Objects.requireNonNull(dataReader, "dataReader must not be null");
    }

    @Override
    public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) throws BeansException {
        if (bean instanceof InMemoryStorage storage) {
            if (initFilePath == null || initFilePath.isBlank()) {
                log.error("Missing or blank required property 'storage.init.file.path'");
                throw new StorageInitializationException(
                        "Property 'storage.init.file.path' must not be blank");
            }
            if (resourceLoader == null) {
                log.error("ResourceLoader was not injected into StorageInitializerBeanPostProcessor");
                throw new StorageInitializationException("ResourceLoader is not configured");
            }

            log.info("Initializing bean '{}' from '{}'", beanName, initFilePath);
            Resource resource = resourceLoader.getResource(initFilePath);
            InitialStorageData initialData = dataReader.read(resource);
            storage.initialize(initialData);
        }
        return bean;
    }
}