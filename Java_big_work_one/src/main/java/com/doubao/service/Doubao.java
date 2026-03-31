package com.doubao.service;

import com.volcengine.ark.runtime.model.responses.content.InputContentItemText;
import com.volcengine.ark.runtime.model.responses.item.ItemEasyMessage;
import com.volcengine.ark.runtime.service.ArkService;
import com.volcengine.ark.runtime.model.responses.request.*;
import com.volcengine.ark.runtime.model.responses.response.ResponseObject;
import com.volcengine.ark.runtime.model.responses.constant.ResponsesConstants;
import com.volcengine.ark.runtime.model.responses.item.MessageContent;
import java.util.Scanner;


public class Doubao {
    public static void main(String[] args) {
        String apiKey = System.getenv("ARK_API_KEY");
        String modelId = System.getenv().getOrDefault("ARK_MODEL_ID", "doubao-seed-1-8-251228");
        // 创建ArkService实例
        ArkService arkService = ArkService.builder().apiKey(apiKey).baseUrl("https://ark.cn-beijing.volces.com/api/v3").build();
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("欢迎使用Doubao对话系统！输入'exit'退出对话");
        
        while (true) {
            System.out.print("用户: ");
            String userInput = scanner.nextLine();
            
            if (userInput.equalsIgnoreCase("exit")) {
                System.out.println("对话结束，再见！");
                break;
            }
            
            CreateResponsesRequest request = CreateResponsesRequest.builder()
                    .model(modelId)
                    .input(ResponsesInput.builder().addListItem(
                            ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                    MessageContent.builder()
                                            .addListItem(InputContentItemText.builder().text(userInput).build())
                                            .build()
                            ).build()
                    ).build())
                    .build();
            
            ResponseObject resp = arkService.createResponse(request);
            // 提取并只显示大模型的实际回复
            if (resp.getOutput() != null && !resp.getOutput().isEmpty()) {
                for (Object item : resp.getOutput()) {
                    if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                        com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                        if (message.getContent() != null && !message.getContent().isEmpty()) {
                            for (Object contentItem : message.getContent()) {
                                if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                    com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                    System.out.println("Doubao: " + textItem.getText());
                                }
                            }
                        }
                    }
                }
            } else {
                System.out.println("Doubao: 未收到有效回复");
            }
            System.out.println();
        }

        scanner.close();
        arkService.shutdownExecutor();
    }
}