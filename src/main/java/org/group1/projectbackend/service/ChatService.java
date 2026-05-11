package org.group1.projectbackend.service;

import org.group1.projectbackend.dto.chat.ChatRequest;
import org.group1.projectbackend.dto.chat.ChatResponse;

public interface ChatService {

    ChatResponse chat(ChatRequest request);
}
