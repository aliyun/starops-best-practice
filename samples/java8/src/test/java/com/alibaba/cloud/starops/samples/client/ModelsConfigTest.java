package com.alibaba.cloud.starops.samples.client;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 模型配置思考强度测试
 * Tests for reasoning effort support in ModelsConfig
 */
class ModelsConfigTest {

    @Test
    void buildModelJsonWithoutEffort() {
        assertEquals("{\"provider\":\"qwen\",\"modelID\":\"qwen3.8-max\"}",
                ModelsConfig.buildModelJson("qwen", "qwen3.8-max"));
        assertEquals("{\"provider\":\"qwen\",\"modelID\":\"qwen3.8-max\"}",
                ModelsConfig.buildModelJson("qwen", "qwen3.8-max", ""));
    }

    @Test
    void buildModelJsonWithEffort() {
        assertEquals("{\"provider\":\"qwen\",\"modelID\":\"qwen3.8-max\",\"reasoningEffort\":\"xhigh\"}",
                ModelsConfig.buildModelJson("qwen", "qwen3.8-max", "xhigh"));
    }

    @Test
    void buildConfigWithModelEffort() {
        assertEquals("{\"model\":{\"provider\":\"qwen\",\"modelID\":\"qwen3.8-max\",\"reasoningEffort\":\"low\"},\"disableThreadData\":false}",
                ModelsConfig.buildConfigWithModel("qwen", "qwen3.8-max", "low"));
        assertFalse(ModelsConfig.buildConfigWithModel("qwen", "qwen3.8-max").contains("reasoningEffort"));
    }

    @Test
    void loadModelsParsesReasoningEffort(@org.junit.jupiter.api.io.TempDir File tmpDir) throws Exception {
        File config = new File(tmpDir, "models.json");
        String json = "{\"providers\":[{\"provider\":\"qwen\",\"displayName\":\"Qwen\",\"models\":["
                + "{\"modelId\":\"qwen4-max\",\"displayName\":\"Qwen 4-Max\",\"shortName\":\"4-Max\","
                + "\"reasoningEffort\":{\"default\":\"high\",\"options\":[\"low\",\"high\",\"xhigh\"]}}]}]}";
        Files.write(config.toPath(), json.getBytes("UTF-8"));

        ModelsConfig cfg = ModelsConfig.loadModels(config.getAbsolutePath());
        assertNotNull(cfg);
        ModelsConfig.Model m = cfg.getProviders().get(0).getModels().get(0);
        assertEquals("qwen4-max", m.getModelId());
        assertNotNull(m.getReasoningEffort(), "reasoningEffort should be parsed");
        assertEquals("high", m.getReasoningEffort().getDefault());
        assertEquals(Arrays.asList("low", "high", "xhigh"), m.getReasoningEffort().getOptions());

        assertTrue(ModelsConfig.validateEffort(cfg, "qwen", "qwen4-max", "xhigh"));
        assertFalse(ModelsConfig.validateEffort(cfg, "qwen", "qwen4-max", "max"));
        assertFalse(ModelsConfig.validateEffort(cfg, "qwen", "nonexistent", "high"));
        assertNotNull(ModelsConfig.getModel(cfg, "qwen", "qwen4-max"));
        assertNull(ModelsConfig.getModel(cfg, "qwen", "nonexistent"));
    }

    @Test
    void listModelFlagsShowsEffort(@org.junit.jupiter.api.io.TempDir File tmpDir) throws Exception {
        File config = new File(tmpDir, "models.json");
        String json = "{\"providers\":[{\"provider\":\"qwen\",\"displayName\":\"Qwen\",\"models\":["
                + "{\"modelId\":\"qwen4-max\",\"displayName\":\"Qwen 4-Max\",\"shortName\":\"4-Max\","
                + "\"reasoningEffort\":{\"default\":\"high\",\"options\":[\"low\",\"high\",\"xhigh\"]}}]}]}";
        Files.write(config.toPath(), json.getBytes("UTF-8"));

        ModelsConfig cfg = ModelsConfig.loadModels(config.getAbsolutePath());
        assertNotNull(cfg);
        String listing = ModelsConfig.listModelFlags(cfg);
        assertTrue(listing.contains("思考强度: low/high/xhigh"), listing);
        assertTrue(listing.contains("默认 high"), listing);
        assertTrue(ModelsConfig.displayMenu(cfg).contains("默认 high"));
    }
}
