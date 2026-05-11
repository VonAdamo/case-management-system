document.addEventListener("DOMContentLoaded", () => {
    const widget = document.querySelector("[data-ai-chat-widget]");

    if (!widget) {
        return;
    }

    const toggleButton = widget.querySelector("[data-ai-chat-toggle]");
    const closeButton = widget.querySelector("[data-ai-chat-close]");
    const panel = widget.querySelector("[data-ai-chat-panel]");
    const form = widget.querySelector("[data-ai-chat-form]");
    const messageList = widget.querySelector("[data-ai-chat-messages]");
    const input = widget.querySelector("[data-ai-chat-input]");
    const personalitySelect = widget.querySelector("[data-ai-chat-personality]");
    const submitButton = widget.querySelector("[data-ai-chat-submit]");
    const csrfHeader = widget.dataset.csrfHeader;
    const csrfToken = widget.dataset.csrfToken;
    const sessionStorageKey = "ai-chat-session-id";

    let isSubmitting = false;

    appendMessage(
        "AI",
        "Hej. Jag kan hjälpa dig med ärenden, dokument och frågor i systemet.",
        "is-system"
    );

    toggleButton.addEventListener("click", () => {
        const isOpen = !panel.hasAttribute("hidden");

        if (isOpen) {
            closePanel();
            return;
        }

        openPanel();
        input.focus();
    });

    closeButton.addEventListener("click", closePanel);

    form.addEventListener("submit", async (event) => {
        event.preventDefault();

        const message = input.value.trim();

        if (!message || isSubmitting) {
            return;
        }

        const personality = personalitySelect.value;
        const sessionId = localStorage.getItem(sessionStorageKey);
        const requestBody = {
            personality,
            message
        };

        if (sessionId) {
            requestBody.sessionId = sessionId;
        }

        appendMessage("Du", message, "is-user");
        input.value = "";

        const loadingMessage = appendMessage("AI", "Hämtar svar...", "is-system");

        setSubmittingState(true);

        try {
            const response = await fetch("/api/v1/chat", {
                method: "POST",
                headers: buildHeaders(csrfHeader, csrfToken),
                body: JSON.stringify(requestBody)
            });

            const responseBody = await response.json().catch(() => ({}));

            loadingMessage.remove();

            if (!response.ok) {
                appendMessage(
                    "AI",
                    responseBody.message || "Något gick fel. Försök igen om en liten stund.",
                    "is-system"
                );
                return;
            }

            if (responseBody.sessionId) {
                localStorage.setItem(sessionStorageKey, responseBody.sessionId);
            }

            appendMessage(
                "AI",
                responseBody.response || "Jag kunde inte tolka något svar just nu.",
                "is-system"
            );
        } catch (error) {
            loadingMessage.remove();
            appendMessage(
                "AI",
                "Jag kunde inte nå AI-tjänsten just nu. Försök igen om en liten stund.",
                "is-system"
            );
        } finally {
            setSubmittingState(false);
            input.focus();
        }
    });

    function openPanel() {
        panel.removeAttribute("hidden");
        toggleButton.setAttribute("aria-expanded", "true");
    }

    function closePanel() {
        panel.setAttribute("hidden", "");
        toggleButton.setAttribute("aria-expanded", "false");
    }

    function appendMessage(author, text, modifierClass) {
        const message = document.createElement("article");
        const title = document.createElement("strong");
        const body = document.createElement("p");

        message.className = "ai-chat-message";

        if (modifierClass) {
            message.classList.add(modifierClass);
        }

        title.textContent = author;
        body.textContent = text;

        message.append(title, body);
        messageList.append(message);
        messageList.scrollTop = messageList.scrollHeight;

        return message;
    }

    function buildHeaders(headerName, token) {
        const headers = {
            "Content-Type": "application/json",
            "Accept": "application/json"
        };

        if (headerName && token) {
            headers[headerName] = token;
        }

        return headers;
    }

    function setSubmittingState(submitting) {
        isSubmitting = submitting;
        input.disabled = submitting;
        personalitySelect.disabled = submitting;
        submitButton.disabled = submitting;
    }
});
