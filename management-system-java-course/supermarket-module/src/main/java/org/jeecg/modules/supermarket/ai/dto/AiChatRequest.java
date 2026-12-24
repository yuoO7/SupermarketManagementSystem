package org.jeecg.modules.supermarket.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiChatRequest {

    @NotBlank(message = "提问内容不能为空")
    @Size(max = 8000, message = "提问内容不能超过8000个字符")
    private String content;

    @Size(max = 20, message = "最多携带20条历史消息")
    private List<@Valid ChatMessage> messages = new ArrayList<>();

    @Data
    public static class ChatMessage {

        @Pattern(regexp = "user|assistant", message = "历史消息角色不合法")
        private String role;

        @Size(max = 12000, message = "单条历史消息不能超过12000个字符")
        private String content;
    }
}
