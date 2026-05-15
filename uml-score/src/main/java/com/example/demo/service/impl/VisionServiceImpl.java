package com.example.demo.service.impl;

import com.example.demo.service.QwenAiService;
import com.example.demo.service.VisionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class VisionServiceImpl implements VisionService {

    @Value("${spring.ai.vision.enabled:false}")
    private boolean visionEnabled;

    private final QwenAiService qwenAiService;

    public VisionServiceImpl(QwenAiService qwenAiService) {
        this.qwenAiService = qwenAiService;
    }

    @Override
    public String parseImageToText(String base64Image, String assignmentType) {
        if (!visionEnabled) {
            return "【系统提示】图像解析功能未开启。请在 application.properties 中配置 spring.ai.vision.enabled=true。";
        }

        // Use Qwen to describe the image in PlantUML format
        String prompt = "请详细分析这张 UML 图片。如果是 " + (assignmentType != null ? assignmentType : "UML") + " 图，请将其转换为 PlantUML 代码格式返回。只返回 PlantUML 代码，不要包含其他解释性文字。不要使用Markdown代码块标记。";
        
        try {
            return qwenAiService.callQwen("", prompt, base64Image);
        } catch (Exception e) {
            return "【系统提示】图像解析失败：" + e.getMessage();
        }
    }
}
