package com.kawa.agent;

import com.kawa.config.AiProperties;
import com.kawa.llm.LlmMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 会话记忆：按 sessionId 存最近几轮问答，纯内存实现（重启即清空）。
 *
 * <p>只保留 user/assistant 的文本，不回放 tool 消息，避免把上一轮的 tool_call_id 带进来导致接口报错。
 */
@Component
public class ConversationMemory {

    private final Map<String, Deque<LlmMessage>> store = new ConcurrentHashMap<>();
    private final int maxMessages;

    public ConversationMemory(AiProperties props) {
        this.maxMessages = Math.max(2, props.getAgent().getMaxHistoryMessages());
    }

    public List<LlmMessage> get(String sessionId) {
        Deque<LlmMessage> deque = store.get(normalize(sessionId));
        return deque == null ? new ArrayList<>() : new ArrayList<>(deque);
    }

    public void append(String sessionId, String question, String answer) {
        String key = normalize(sessionId);
        Deque<LlmMessage> deque = store.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            deque.addLast(LlmMessage.user(question));
            if (answer != null && !answer.isEmpty()) {
                deque.addLast(LlmMessage.assistant(answer));
            }
            while (deque.size() > maxMessages) {
                deque.pollFirst();
            }
        }
    }

    public void clear(String sessionId) {
        store.remove(normalize(sessionId));
    }

    public int sessionCount() {
        return store.size();
    }

    private static String normalize(String sessionId) {
        return sessionId == null || sessionId.trim().isEmpty() ? "anonymous" : sessionId.trim();
    }
}
