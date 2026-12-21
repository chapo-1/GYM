package com.gym.crm.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StorageInitializerBeanPostProcessorTest {

    @Mock
    private ResourceLoader resourceLoader;

    @Mock
    private Resource resource;

    @Mock
    private StorageDataReader dataReader;

    @Mock
    private InMemoryStorage storage;

    private StorageInitializerBeanPostProcessor postProcessor;

    @BeforeEach
    void setUp() {
        postProcessor = new StorageInitializerBeanPostProcessor();
        postProcessor.setResourceLoader(resourceLoader);
        postProcessor.setDataReader(dataReader);
    }

    @Test
    void ignoresNonStorageBeans() {
        Object otherBean = new Object();

        Object result = postProcessor.postProcessAfterInitialization(otherBean, "otherBean");

        assertSame(otherBean, result);
        verifyNoInteractions(resourceLoader, dataReader, storage);
    }

    @Test
    void initializesInMemoryStorageBeanFromConfiguredPath() {
        String path = "classpath:data/init-data.json";
        InitialStorageData data = new InitialStorageData(List.of(), List.of(), List.of());

        postProcessor.setInitFilePath(path);
        when(resourceLoader.getResource(path)).thenReturn(resource);
        when(dataReader.read(resource)).thenReturn(data);

        Object result = postProcessor.postProcessAfterInitialization(storage, "inMemoryStorage");

        assertSame(storage, result);
        verify(resourceLoader).getResource(path);
        verify(dataReader).read(resource);
        verify(storage).initialize(data);
    }

    @Test
    void throwsWhenInitFilePathIsMissingOrBlank() {
        assertThrows(StorageInitializationException.class,
                () -> postProcessor.postProcessAfterInitialization(storage, "inMemoryStorage"));

        postProcessor.setInitFilePath("   ");
        assertThrows(StorageInitializationException.class,
                () -> postProcessor.postProcessAfterInitialization(storage, "inMemoryStorage"));
    }

    @Test
    void throwsWhenResourceLoaderNotConfigured() {
        StorageInitializerBeanPostProcessor unconfigured = new StorageInitializerBeanPostProcessor();
        unconfigured.setInitFilePath("classpath:data/init-data.json");

        assertThrows(StorageInitializationException.class,
                () -> unconfigured.postProcessAfterInitialization(storage, "inMemoryStorage"));
    }

    @SuppressWarnings("DataFlowIssue")
    @Test
    void settersRejectNullCollaborators() {
        assertThrows(NullPointerException.class, () -> postProcessor.setResourceLoader(null));
        assertThrows(NullPointerException.class, () -> postProcessor.setDataReader(null));
    }
}