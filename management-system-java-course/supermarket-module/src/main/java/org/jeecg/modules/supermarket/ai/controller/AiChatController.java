package org.jeecg.modules.supermarket.ai.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.jeecg.modules.supermarket.ai.ChatTool;
import org.jeecg.modules.supermarket.ai.QwenChatService;
import org.jeecg.modules.supermarket.ai.dto.AiChatRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@RestController
@RequestMapping("/airag/chat")
@RequiredArgsConstructor
public class AiChatController {
    private final QwenChatService chat;

    @Value("${jeecg.ai-chat.enabled:false}")
    private boolean enabled;

    @PostMapping(value = "/send", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter send(@Valid @RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(chat.timeoutMillis());
        if (!enabled) {
            emitter.completeWithError(new IllegalStateException("AI助手尚未启用"));
            return emitter;
        }
        // Shiro's subject is bound to the request thread. Pass only the immutable allowlist.
        Set<ChatTool> allowed = currentTools();
        AtomicBoolean closed = new AtomicBoolean();
        emitter.onCompletion(() -> closed.set(true));
        emitter.onTimeout(() -> closed.set(true));
        emitter.onError(error -> closed.set(true));
        CompletableFuture.runAsync(() -> {
            try {
                chat.chat(request, allowed, (chunk, replace) -> sendText(emitter, chunk, replace), closed::get);
                if (!closed.get()) finish(emitter);
            } catch (UncheckedIOException disconnected) {
                emitter.completeWithError(disconnected.getCause());
            } catch (Exception e) {
                if (closed.get()) return;
                log.warn("AI 对话中断，异常类型 {}", e.getClass().getSimpleName());
                try {
                    sendText(emitter, "AI 服务暂时无法完成回答，请稍后重试。", true);
                    finish(emitter);
                } catch (IOException | IllegalStateException disconnected) {
                    emitter.completeWithError(disconnected);
                }
            }
        });
        return emitter;
    }

    private Set<ChatTool> currentTools() {
        try {
            return ChatTool.allowed(SecurityUtils.getSubject());
        } catch (RuntimeException e) {
            log.warn("AI 查询权限读取失败，已关闭数据工具，异常类型 {}", e.getClass().getSimpleName());
            return Set.of();
        }
    }

    private void sendText(SseEmitter emitter, String content, boolean replace) throws IOException {
        emitter.send(SseEmitter.event().name("MESSAGE").data(Map.of("content", content, "replace", replace)));
    }

    private void finish(SseEmitter emitter) throws IOException {
        emitter.send(SseEmitter.event().name("DONE").data("[DONE]"));
        emitter.complete();
    }
}
