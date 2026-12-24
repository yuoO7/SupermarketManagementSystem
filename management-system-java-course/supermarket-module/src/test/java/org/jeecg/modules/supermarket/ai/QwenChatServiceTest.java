package org.jeecg.modules.supermarket.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.jeecg.modules.supermarket.ai.controller.AiChatController;
import org.jeecg.modules.supermarket.ai.dto.AiChatRequest;
import org.jeecg.modules.supermarket.mapper.AiInventoryMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QwenChatServiceTest {
    private final ObjectMapper json = new ObjectMapper();
    private final AiInventoryMapper inventory = mock(AiInventoryMapper.class);
    private final QwenChatService chat = new QwenChatService(json, new ChatToolService(json, inventory, null));
    private final List<JsonNode> requests = new CopyOnWriteArrayList<>();
    private final Queue<String> replies = new ArrayDeque<>();
    private final List<String> output = new ArrayList<>();
    private final AiChatRequest request = new AiChatRequest();
    private HttpServer server;

    private void receive(String chunk, boolean replace) {
        if (replace) output.clear();
        output.add(chunk);
    }

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            try (exchange) {
                if (!"Bearer test-key".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(401, -1);
                    return;
                }
                requests.add(json.readTree(exchange.getRequestBody()));
                String reply = replies.remove();
                String responseType = reply.startsWith("data:") ? "text/event-stream" : "application/json";
                exchange.getResponseHeaders().add("Content-Type", responseType + "; charset=UTF-8");
                byte[] body = reply.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        ReflectionTestUtils.setField(chat, "apiHost", "http://127.0.0.1:" + server.getAddress().getPort() + "/");
        ReflectionTestUtils.setField(chat, "apiKey", "test-key");
        ReflectionTestUtils.setField(chat, "model", "qwen4-max");
        request.setContent("请继续");
    }

    @AfterEach
    void close() {
        server.stop(0);
    }

    @Test
    void actualEndpointUsesRequestPermissionsAndOnlyCompletesAfterTheAnswer() throws Exception {
        var controller = new AiChatController(chat);
        ReflectionTestUtils.setField(controller, "enabled", true);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        Subject subject = mock(Subject.class);
        when(subject.getPrincipal()).thenReturn("operator");
        when(subject.isPermitted("supermarket:inventory:list")).thenReturn(true);
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{}"}}]}}]}
                data: [DONE]
                """);
        replies.add("""
                data: {"choices":[{"delta":{"content":"无库存记录"}}]}
                data: [DONE]
                """);
        ThreadContext.bind(subject);
        try {
            var result = mvc.perform(post("/airag/chat/send").contentType("application/json")
                            .content(json.writeValueAsBytes(request)))
                    .andExpect(request().asyncStarted()).andReturn();
            var response = mvc.perform(asyncDispatch(result)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            assertThat(response).containsSubsequence("event:MESSAGE", "无库存记录", "event:DONE", "[DONE]")
                    .containsOnlyOnce("event:DONE").doesNotContain("tool_calls", "test-key");
            assertThat(requests.get(0).path("tools")).hasSize(2);
            verify(inventory).stock(any(), isNull(), eq(false), eq(11));
        } finally {
            ThreadContext.unbindSubject();
        }
    }

    @Test
    void plainChatKeepsHistoryAndStreamsTextOnly() throws IOException {
        var history = new AiChatRequest.ChatMessage();
        history.setRole("assistant");
        history.setContent("之前的答案");
        request.getMessages().add(history);
        replies.add("""
                data: {"choices":[{"delta":{"reasoning_content":"internal"}}]}
                data: {"choices":[{"delta":{"content":"你"}}]}
                data: {"choices":[{"delta":{"content":"好"}}]}
                data: [DONE]
                """);
        chat.chat(request, Set.of(), this::receive, () -> false);
        assertThat(requests).hasSize(1);
        assertThat(requests.get(0).has("tools")).isFalse();
        assertThat(requests.get(0).at("/messages/1/content").asText()).isEqualTo("之前的答案");
        assertThat(output).containsExactly("你", "好");
    }

    @Test
    void joinsInterleavedCallsAndReturnsResultsByIdBeforeFinalAnswer() throws IOException {
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{\\\"key"}}]}}]}
                data: {"choices":[{"delta":{"tool_calls":[{"index":1,"id":"y","function":{"name":"sales_trend","arguments":"{}"}}]}}]}
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"word\\\":\\\"茶\\\"}"}}]},"finish_reason":"tool_calls"}]}
                data: [DONE]
                """);
        replies.add("""
                data: {"choices":[{"delta":{"content":"没有匹配记录"}}]}
                data: [DONE]
                """);
        chat.chat(request, Set.of(ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(requests).hasSize(2);
        assertThat(requests.get(0).at("/tools/0/function/name").asText()).isEqualTo("query_inventory");
        var messages = requests.get(1).get("messages");
        assertThat(messages.at("/2/tool_calls/0/function/arguments").asText()).isEqualTo("{\"keyword\":\"茶\"}");
        assertThat(messages.at("/3/tool_call_id").asText()).isEqualTo("x");
        assertThat(json.readTree(messages.at("/3/content").asText()).path("ok").asBoolean()).isTrue();
        assertThat(messages.at("/4/tool_call_id").asText()).isEqualTo("y");
        assertThat(messages.at("/4/content").asText()).contains("FORBIDDEN");
        verify(inventory).stock(any(), eq("茶"), eq(false), eq(11));
        assertThat(output).containsExactly("没有匹配记录");
    }

    @Test
    void neverExecutesTruncatedCalls() throws IOException {
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{}"}}]}}]}
                """);
        replies.add(replies.element());
        chat.chat(request, Set.of(ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(requests).hasSize(2);
        assertThat(output).containsExactly("模型响应中断，请稍后重试。");
        verifyNoInteractions(inventory);
    }

    @Test
    void interruptionReplaysOnlyFinalRoundAndReplacesPartialText() throws IOException {
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{}"}}]}}]}
                data: [DONE]
                """);
        replies.add("data: {\"choices\":[{\"delta\":{\"content\":\"部分回答\"}}]}\n");
        replies.add("""
                {"choices":[{"message":{"role":"assistant","content":"完整回答"},"finish_reason":"stop"}]}
                """);
        chat.chat(request, Set.of(ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(output).containsExactly("完整回答");
        assertThat(requests).hasSize(3);
        assertThat(requests.get(1).path("stream").asBoolean()).isTrue();
        assertThat(requests.get(2).path("stream").asBoolean()).isFalse();
        assertThat(requests.get(2).path("messages")).isEqualTo(requests.get(1).path("messages"));
        verify(inventory).stock(any(), isNull(), eq(false), eq(11));
    }

    @Test
    void eachRoundRecoversIndependentlyWhenBothToolSelectionAndAnswerDisconnect() throws IOException {
        request.setContent("按近 30 天销量给出一周进货建议");
        replies.add("data: {\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}\n");
        replies.add("""
                {"choices":[{"message":{"role":"assistant","content":null,"tool_calls":[
                  {"id":"a","type":"function","function":{"name":"suggest_restock","arguments":"{}"}},
                  {"id":"b","type":"function","function":{"name":"query_inventory","arguments":"{}"}}
                ]},"finish_reason":"tool_calls"}]}
                """);
        replies.add("{\"choices\":[{\"message\":{\"content\":\"未完成");
        replies.add("""
                {"choices":[{"message":{"role":"assistant","content":"本周无需补货。"},"finish_reason":"stop"}]}
                """);
        chat.chat(request, Set.of(ChatTool.RESTOCK, ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(output).containsExactly("本周无需补货。");
        assertThat(requests).hasSize(4);
        assertThat(requests.get(0).path("stream").asBoolean()).isTrue();
        for (JsonNode retry : requests.subList(1, 4)) {
            assertThat(retry.path("stream").asBoolean(true)).isFalse();
            assertThat(retry.path("enable_thinking").asBoolean(true)).isFalse();
        }
        assertThat(requests.get(2)).isEqualTo(requests.get(3));
        assertThat(requests.get(2).at("/messages/3/tool_call_id").asText()).isEqualTo("a");
        assertThat(requests.get(2).at("/messages/4/tool_call_id").asText()).isEqualTo("b");
        verify(inventory).demand(any(), any(), any(), isNull());
        verify(inventory).stock(any(), isNull(), eq(false), eq(11));
    }

    @Test
    void completeToolFinishDoesNotRequireAnotherNetworkRead() throws IOException {
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{}"}}]},"finish_reason":"tool_calls"}]}
                """);
        replies.add("data: {\"choices\":[{\"delta\":{\"content\":\"查询完成\"},\"finish_reason\":\"stop\"}]}\n");
        chat.chat(request, Set.of(ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(requests).hasSize(2);
        assertThat(requests.get(1).path("stream").asBoolean()).isTrue();
        assertThat(output).containsExactly("查询完成");
        verify(inventory).stock(any(), isNull(), eq(false), eq(11));
    }

    @Test
    void interruptedRestockUsesOriginalDataWithoutSecondQuery() throws IOException {
        replies.add("""
                data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"suggest_restock","arguments":"{}"}}]}}]}
                data: [DONE]
                """);
        replies.add("data: {\"choices\":[{\"delta\":{\"content\":\"数据范围（近\"}}]}\n");
        replies.add("");
        when(inventory.demand(any(), any(), any(), isNull())).thenReturn(List.of(
                new AiInventoryMapper.Demand("鲜奶", "001", "瓶", BigDecimal.TEN, BigDecimal.ONE,
                        BigDecimal.valueOf(31), BigDecimal.ONE),
                new AiInventoryMapper.Demand("薯片", "002", "包", new BigDecimal("20.000"),
                        new BigDecimal("10.000"), BigDecimal.ZERO, BigDecimal.ZERO)));
        chat.chat(request, Set.of(ChatTool.RESTOCK), this::receive, () -> false);
        assertThat(output).singleElement().asString().contains("系统直接计算", "鲜奶", "瓶", "| 16 |")
                .contains("| 薯片 | 包 | 0 | 0 | 20 | 10 | 10 |")
                .doesNotContain("数据范围（近", "E+");
        verify(inventory).demand(any(), any(), any(), isNull());
    }

    @Test
    void offlineWeeklyShortcutStillEnforcesAccess() throws IOException {
        request.setContent("按近 30 天销量给出一周进货建议");
        replies.add("");
        replies.add("");
        chat.chat(request, Set.of(), this::receive, () -> false);
        verifyNoInteractions(inventory);
        replies.add("");
        replies.add("");
        chat.chat(request, Set.of(ChatTool.RESTOCK), this::receive, () -> false);
        assertThat(output).singleElement().asString().contains("暂无需要补货的商品", "×7/30");
        verify(inventory).demand(any(), any(), any(), isNull());
    }

    @Test
    void handshakeClosedTwiceStillProducesWeeklyReport() throws Exception {
        try (var peer = new ServerSocket()) {
            peer.bind(new InetSocketAddress("127.0.0.1", 0));
            peer.setSoTimeout(5000);
            var handshakes = CompletableFuture.runAsync(() -> {
                for (int attempt = 0; attempt < 2; attempt++) {
                    try (var socket = peer.accept()) {
                        socket.setSoTimeout(3000);
                        // Close immediately after receiving the client hello.
                        assertThat(socket.getInputStream().read()).isEqualTo(22);
                    } catch (IOException e) {
                        throw new AssertionError(e);
                    }
                }
            });
            ReflectionTestUtils.setField(chat, "apiHost", "https://127.0.0.1:" + peer.getLocalPort());
            request.setContent("按近 30 天销量给出一周进货建议");
            chat.chat(request, Set.of(ChatTool.RESTOCK), this::receive, () -> false);
            handshakes.get(6, TimeUnit.SECONDS);
            assertThat(output).singleElement().asString().contains("系统直接计算", "×7/30");
            verify(inventory).demand(any(), any(), any(), isNull());
        }
    }

    @Test
    void browserDisconnectDoesNotRetryProvider() {
        replies.add("data: {\"choices\":[{\"delta\":{\"content\":\"回答\"}}]}\n");
        assertThatThrownBy(() -> chat.chat(request, Set.of(), (text, replace) -> {
            throw new IOException("client closed");
        }, () -> false)).isInstanceOf(java.io.UncheckedIOException.class);
        assertThat(requests).hasSize(1);
    }

    @Test
    void repeatedCallsEndWithATextOnlyRound() throws IOException {
        for (int i = 0; i < 4; i++) {
            replies.add("""
                    data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"x","function":{"name":"query_inventory","arguments":"{}"}}]}}]}
                    data: [DONE]
                    """);
        }
        replies.add("data: {\"choices\":[{\"delta\":{\"content\":\"完成\"}}]}\ndata: [DONE]\n");
        chat.chat(request, Set.of(ChatTool.INVENTORY), this::receive, () -> false);
        assertThat(requests).hasSize(5);
        assertThat(requests.get(4).has("tools")).isFalse();
        assertThat(output).containsExactly("完成");
    }
}
