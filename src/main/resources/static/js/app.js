(function () {
    'use strict';

    if (!localStorage.getItem('aura_token')) {
        window.location.href = '/login.html';
        return;
    }

    const logoutBtn = document.getElementById('logoutBtn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', () => {
            localStorage.removeItem('aura_token');
            localStorage.removeItem('aura_user');
            localStorage.removeItem('aura_groq_key');
            localStorage.removeItem('aura_gemini_key');
            localStorage.removeItem('aura_openrouter_key');
            localStorage.removeItem('aura_nvidia_key');
            localStorage.removeItem('aura_omniroute_key');
            window.location.href = '/login.html';
        });
    }

    let currentConversationId = null;
    let isStreaming = false;
    let activeAbortController = null;
    let webSearchEnabled = false;
    let deepResearchEnabled = false;
    let pendingAttachments = [];
    const MAX_FILE_BYTES = 20 * 1024 * 1024; // 20 MB

    const chatInput = document.getElementById('chatInput');
    const sendBtn = document.getElementById('sendBtn');
    const newChatBtn = document.getElementById('newChatBtn');
    const chatHistory = document.getElementById('chatHistory');
    const searchChats = document.getElementById('searchChats');
    const messagesContainer = document.getElementById('messagesContainer');
    const welcomeScreen = document.getElementById('welcomeScreen');
    const chatScroll = document.getElementById('chatScroll');
    const statusPill = document.getElementById('statusPill');
    const statusText = document.getElementById('statusText');
    const attachBtn = document.getElementById('attachBtn');
    const fileInput = document.getElementById('fileInput');
    const attachmentTray = document.getElementById('attachmentTray');
    const webSearchToggle = document.getElementById('webSearchToggle');
    const deepResearchToggle = document.getElementById('deepResearchToggle');
    const modelSelect = document.getElementById('modelSelect');
    const themeToggleBtn = document.getElementById('themeToggleBtn');
    const settingsBtn = document.getElementById('settingsBtn');
    const settingsModal = document.getElementById('settingsModal');
    const closeSettingsBtn = document.getElementById('closeSettingsBtn');
    const saveSettingsBtn = document.getElementById('saveSettingsBtn');
    const sidebar = document.getElementById('sidebar');
    const sidebarBackdrop = document.getElementById('sidebarBackdrop');
    const toggleSidebarBtn = document.getElementById('toggleSidebarBtn');
    const closeSidebar = () => {
        sidebar.classList.remove('open');
        if (sidebarBackdrop) sidebarBackdrop.classList.remove('open');
    };

    // Init theme
    const savedTheme = localStorage.getItem('aura_theme') || 'dark';
    if (savedTheme === 'light') document.documentElement.setAttribute('data-theme', 'light');

    themeToggleBtn.addEventListener('click', () => {
        const isLight = document.documentElement.getAttribute('data-theme') === 'light';
        if (isLight) {
            document.documentElement.removeAttribute('data-theme');
            localStorage.setItem('aura_theme', 'dark');
        } else {
            document.documentElement.setAttribute('data-theme', 'light');
            localStorage.setItem('aura_theme', 'light');
        }
    });

    if (toggleSidebarBtn) {
        toggleSidebarBtn.addEventListener('click', () => {
            const isOpen = sidebar.classList.toggle('open');
            if (sidebarBackdrop) sidebarBackdrop.classList.toggle('open', isOpen);
        });
    }
    if (sidebarBackdrop) {
        sidebarBackdrop.addEventListener('click', closeSidebar);
    }

    webSearchToggle.addEventListener('click', () => {
        webSearchEnabled = !webSearchEnabled;
        webSearchToggle.classList.toggle('active', webSearchEnabled);
    });

    if (deepResearchToggle) {
        deepResearchToggle.addEventListener('click', () => {
            deepResearchEnabled = !deepResearchEnabled;
            deepResearchToggle.classList.toggle('active', deepResearchEnabled);
        });
    }

    // Settings Modal
    settingsBtn.addEventListener('click', () => {
        document.getElementById('groqKeyInput').value = localStorage.getItem('aura_groq_key') || '';
        document.getElementById('geminiKeyInput').value = localStorage.getItem('aura_gemini_key') || '';
        document.getElementById('openrouterKeyInput').value = localStorage.getItem('aura_openrouter_key') || '';
        document.getElementById('nvidiaKeyInput').value = localStorage.getItem('aura_nvidia_key') || '';
        document.getElementById('omnirouteKeyInput').value = localStorage.getItem('aura_omniroute_key') || '';
        settingsModal.style.display = 'flex';
    });
    closeSettingsBtn.addEventListener('click', () => settingsModal.style.display = 'none');
    saveSettingsBtn.addEventListener('click', async () => {
        localStorage.setItem('aura_groq_key', document.getElementById('groqKeyInput').value.trim());
        localStorage.setItem('aura_gemini_key', document.getElementById('geminiKeyInput').value.trim());
        localStorage.setItem('aura_openrouter_key', document.getElementById('openrouterKeyInput').value.trim());
        localStorage.setItem('aura_nvidia_key', document.getElementById('nvidiaKeyInput').value.trim());
        localStorage.setItem('aura_omniroute_key', document.getElementById('omnirouteKeyInput').value.trim());
        settingsModal.style.display = 'none';
        await syncModels();
    });

    async function syncModels() {
        try {
            const res = await fetch('/api/models/sync', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    custom_groq_key: localStorage.getItem('aura_groq_key') || null,
                    custom_gemini_key: localStorage.getItem('aura_gemini_key') || null,
                    custom_openrouter_key: localStorage.getItem('aura_openrouter_key') || null,
                    custom_nvidia_key: localStorage.getItem('aura_nvidia_key') || null,
                    custom_omniroute_key: localStorage.getItem('aura_omniroute_key') || null
                })
            });
            const data = await res.json();
            if (data.models && data.models.length) {
                const prev = modelSelect.value;
                modelSelect.innerHTML = '';
                data.models.forEach(m => {
                    const opt = document.createElement('option');
                    opt.value = `${m.provider}|${m.id}`;
                    opt.textContent = m.name;
                    modelSelect.appendChild(opt);
                });
                if ([...modelSelect.options].some(o => o.value === prev)) {
                    modelSelect.value = prev;
                }
            }
        } catch (_) {}
    }

    const SEND_ICON = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><line x1="12" y1="19" x2="12" y2="5"/><polyline points="5 12 12 5 19 12"/></svg>';
    const STOP_ICON = '<svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="5" y="5" width="14" height="14" rx="2"/></svg>';

    function setStreamingUi(streaming) {
        isStreaming = streaming;
        if (streaming) {
            sendBtn.innerHTML = STOP_ICON;
            sendBtn.title = 'Stop Generating';
            sendBtn.style.background = '#ef4444';
        } else {
            sendBtn.innerHTML = SEND_ICON;
            sendBtn.title = 'Send Message (Enter)';
            sendBtn.style.background = '';
        }
    }

    function stopGeneration() {
        if (activeAbortController) {
            activeAbortController.abort();
            activeAbortController = null;
        }
        setStreamingUi(false);
        statusPill.style.display = 'none';
    }

    async function handleFiles(files) {
        const isHosted = window.location.hostname === 'auraainet.xyz' || window.location.hostname === 'www.auraainet.xyz';
        const uploadUrl = isHosted ? 'https://aura-ai-world.onrender.com/api/upload' : '/api/upload';
        for (const file of files) {
            if (file.size > MAX_FILE_BYTES) {
                alert(`"${file.name}" exceeds the 20 MB limit.`);
                continue;
            }
            const formData = new FormData();
            formData.append('file', file);
            try {
                const res = await fetch(uploadUrl, { method: 'POST', body: formData });
                const data = await res.json();
                if (data.success) {
                    pendingAttachments.push(data);
                    renderAttachments();
                } else {
                    alert(data.error || 'Upload failed');
                }
            } catch (err) {
                alert('Upload error: ' + err.message);
            }
        }
    }

    // File Upload (up to 20 MB) + Drag & Drop
    attachBtn.addEventListener('click', () => fileInput.click());
    fileInput.addEventListener('change', async (e) => {
        await handleFiles(e.target.files);
        fileInput.value = '';
    });

    const dropZone = document.querySelector('.main-area');
    if (dropZone) {
        ['dragenter', 'dragover'].forEach(evt => {
            dropZone.addEventListener(evt, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.style.outline = '2px dashed var(--accent)';
                dropZone.style.outlineOffset = '-6px';
            });
        });
        ['dragleave', 'drop'].forEach(evt => {
            dropZone.addEventListener(evt, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.style.outline = '';
                dropZone.style.outlineOffset = '';
            });
        });
        dropZone.addEventListener('drop', async (e) => {
            if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length) {
                await handleFiles(e.dataTransfer.files);
            }
        });
    }

    function renderAttachments() {
        attachmentTray.innerHTML = '';
        pendingAttachments.forEach((att, idx) => {
            const pill = document.createElement('div');
            pill.className = 'att-pill';
            const sizeKb = Math.max(1, Math.round(att.size / 1024));
            pill.innerHTML = `<span>📄 ${att.name} (${sizeKb} KB)</span><button data-idx="${idx}">✕</button>`;
            pill.querySelector('button').addEventListener('click', () => {
                pendingAttachments.splice(idx, 1);
                renderAttachments();
            });
            attachmentTray.appendChild(pill);
        });
    }

    // Input auto-resize & Enter to send
    chatInput.addEventListener('input', () => {
        chatInput.style.height = 'auto';
        chatInput.style.height = Math.min(chatInput.scrollHeight, 160) + 'px';
    });
    chatInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendMessage();
        }
    });
    sendBtn.addEventListener('click', () => {
        if (isStreaming) stopGeneration();
        else sendMessage();
    });

    document.querySelectorAll('.suggestion-card').forEach(card => {
        card.addEventListener('click', () => {
            chatInput.value = card.dataset.msg;
            sendMessage();
        });
    });

    newChatBtn.addEventListener('click', () => {
        currentConversationId = null;
        messagesContainer.innerHTML = '';
        welcomeScreen.style.display = 'block';
        closeSidebar();
    });

    async function loadConversations() {
        try {
            const res = await fetch('/api/chat/conversations');
            const list = await res.json();
            renderHistory(list);
        } catch (_) {}
    }

    function renderHistory(list) {
        const q = (searchChats.value || '').toLowerCase();
        chatHistory.innerHTML = '';
        list.filter(c => c.title.toLowerCase().includes(q)).forEach(c => {
            const item = document.createElement('div');
            item.className = 'history-item' + (c.id === currentConversationId ? ' active' : '');
            item.innerHTML = `<span class="history-title">${escapeHtml(c.title)}</span><button class="history-del" title="Delete">✕</button>`;
            item.querySelector('.history-title').addEventListener('click', () => openConversation(c.id));
            item.querySelector('.history-del').addEventListener('click', async (e) => {
                e.stopPropagation();
                await fetch(`/api/chat/conversations/${c.id}`, { method: 'DELETE' });
                if (currentConversationId === c.id) newChatBtn.click();
                loadConversations();
            });
            chatHistory.appendChild(item);
        });
    }
    searchChats.addEventListener('input', loadConversations);

    async function openConversation(id) {
        currentConversationId = id;
        welcomeScreen.style.display = 'none';
        messagesContainer.innerHTML = '';
        const res = await fetch(`/api/chat/conversations/${id}/messages`);
        const msgs = await res.json();
        msgs.forEach(m => appendMessage(m.role, m.content));
        closeSidebar();
        loadConversations();
    }

    async function sendMessage() {
        if (isStreaming) return;
        const rawText = chatInput.value.trim();
        if (!rawText && pendingAttachments.length === 0) return;

        let text = rawText || 'Analyze the attached document(s) and summarize the key points.';
        if (webSearchEnabled && !text.toLowerCase().includes('[search web]')) {
            text = '[Search web] ' + text;
        }

        const attachmentsToSend = [...pendingAttachments];
        pendingAttachments = [];
        renderAttachments();

        welcomeScreen.style.display = 'none';
        const displayUser = attachmentsToSend.length
            ? `${rawText || 'Analyze attached document(s)'}\n\n[Attached: ${attachmentsToSend.map(a => a.name).join(', ')}]`
            : rawText;
        appendMessage('user', displayUser);

        chatInput.value = '';
        chatInput.style.height = 'auto';
        activeAbortController = new AbortController();
        setStreamingUi(true);
        statusPill.style.display = 'flex';
        statusText.textContent = 'Connecting to AURA Java Core...';

        const [provider, model] = (modelSelect.value || 'auto|auto').split('|');
        const botBodyEl = createBotMessage();
        let buffer = '';
        let sourcesList = [];

        try {
            const res = await fetch('/api/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                signal: activeAbortController.signal,
                body: JSON.stringify({
                    conversationId: currentConversationId,
                    message: text,
                    provider,
                    model,
                    deepResearch: deepResearchEnabled,
                    attachments: attachmentsToSend,
                    custom_groq_key: localStorage.getItem('aura_groq_key') || null,
                    custom_gemini_key: localStorage.getItem('aura_gemini_key') || null,
                    custom_openrouter_key: localStorage.getItem('aura_openrouter_key') || null,
                    custom_nvidia_key: localStorage.getItem('aura_nvidia_key') || null,
                    custom_omniroute_key: localStorage.getItem('aura_omniroute_key') || null
                })
            });

            const reader = res.body.getReader();
            const decoder = new TextDecoder();
            let sseBuf = '';
            let currentEvent = '';

            while (true) {
                const { done, value } = await reader.read();
                if (done) break;
                sseBuf += decoder.decode(value, { stream: true });
                const lines = sseBuf.split('\n');
                sseBuf = lines.pop() || '';

                for (const line of lines) {
                    const trimmed = line.trim();
                    if (trimmed.startsWith('event:')) {
                        currentEvent = trimmed.substring(6).trim();
                    } else if (trimmed.startsWith('data:')) {
                        const dataStr = trimmed.substring(5).trim();
                        if (!dataStr) continue;
                        try {
                            const data = JSON.parse(dataStr);
                            if (currentEvent === 'conversation_id') {
                                currentConversationId = data.conversation_id;
                            } else if (currentEvent === 'status') {
                                statusText.textContent = data.content || 'Thinking...';
                            } else if (currentEvent === 'sources') {
                                sourcesList = data.sources || [];
                            } else if (currentEvent === 'document') {
                                const docCard = document.createElement('div');
                                docCard.style.cssText = 'margin-top:12px;padding:10px 14px;border-radius:10px;background:var(--bg-surface);border:1px solid var(--border-subtle);display:flex;align-items:center;justify-content:space-between;gap:12px;';
                                docCard.innerHTML = `<span style="font-size:13px;font-weight:500;">📄 ${escapeHtml(data.filename)}</span><a href="${data.downloadUrl}" download="${escapeHtml(data.filename)}" style="padding:6px 12px;border-radius:8px;background:var(--accent);color:#fff;text-decoration:none;font-size:12.5px;font-weight:600;">Download ${escapeHtml(data.format)}</a>`;
                                botBodyEl.parentElement.appendChild(docCard);
                            } else if (currentEvent === 'token') {
                                statusPill.style.display = 'none';
                                buffer += data.content || '';
                                botBodyEl.innerHTML = marked.parse(buffer);
                                chatScroll.scrollTop = chatScroll.scrollHeight;
                            } else if (currentEvent === 'error') {
                                botBodyEl.innerHTML = `<p style="color:#ef4444;">⚠️ ${escapeHtml(data.message || 'Error')}</p>`;
                            }
                        } catch (_) {}
                        currentEvent = '';
                    }
                }
            }

            if (sourcesList.length) {
                const srcDiv = document.createElement('div');
                srcDiv.className = 'sources-bar';
                sourcesList.forEach((s, i) => {
                    const a = document.createElement('a');
                    a.className = 'source-chip';
                    a.href = s.url;
                    a.target = '_blank';
                    a.rel = 'noopener noreferrer';
                    a.textContent = `[${i + 1}] ${s.title}`;
                    srcDiv.appendChild(a);
                });
                botBodyEl.appendChild(srcDiv);
            }

            botBodyEl.querySelectorAll('pre code').forEach(el => hljs.highlightElement(el));
            loadConversations();
        } catch (err) {
            if (err.name !== 'AbortError') {
                botBodyEl.innerHTML = `<p style="color:#ef4444;">⚠️ Connection error: ${escapeHtml(err.message)}</p>`;
            }
        } finally {
            activeAbortController = null;
            setStreamingUi(false);
            statusPill.style.display = 'none';
        }
    }

    function appendMessage(role, content) {
        if (role === 'user') {
            const div = document.createElement('div');
            div.className = 'message user';
            div.innerHTML = `<div class="msg-bubble">${escapeHtml(content)}</div>`;
            messagesContainer.appendChild(div);
        } else {
            const body = createBotMessage();
            body.innerHTML = marked.parse(content);
            body.querySelectorAll('pre code').forEach(el => hljs.highlightElement(el));
        }
        chatScroll.scrollTop = chatScroll.scrollHeight;
    }

    function createBotMessage() {
        const div = document.createElement('div');
        div.className = 'message assistant';
        div.innerHTML = `
            <img src="/assets/aura-logo.png" alt="AURA AI" class="avatar-bot">
            <div class="msg-content" style="flex:1;min-width:0;">
                <div class="msg-body"></div>
                <div class="msg-actions">
                    <button class="msg-action-btn copy-btn">Copy</button>
                </div>
            </div>`;
        const body = div.querySelector('.msg-body');
        div.querySelector('.copy-btn').addEventListener('click', (e) => {
            navigator.clipboard.writeText(body.innerText);
            e.target.textContent = 'Copied!';
            setTimeout(() => e.target.textContent = 'Copy', 1500);
        });
        messagesContainer.appendChild(div);
        return body;
    }

    function escapeHtml(str) {
        return String(str).replace(/[&<>"']/g, m => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[m]));
    }

    loadConversations();
    syncModels();
})();
