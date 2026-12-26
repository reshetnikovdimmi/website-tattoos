/* ============================================================
   CHAT MODULE — polling and safe message rendering
   ------------------------------------------------------------
   Markup contract (shared with the admin chat thread):
     [data-thread]                 root, data-thread="user" | "admin"
     [data-conversation-id]        required for data-thread="admin"
     [data-chat-messages]          message list inside the root
     [data-chat-empty]             empty state inside the root
     [data-message-id]             server-rendered message element

   The send form is intentionally left alone: it is a normal POST
   followed by a redirect (PRG), so CSRF and validation work as usual.
   ============================================================ */
(function (window, document) {
    'use strict';

    var POLL_INTERVAL = 5000;

    var thread = null;
    var messagesList = null;
    var emptyState = null;
    var seenIds = new Set();
    var maxId = 0;
    var pollTimer = null;
    var polling = false;

    function toNumber(value) {
        var parsed = parseInt(value, 10);
        return isNaN(parsed) ? 0 : parsed;
    }

    function pad(value) {
        return value < 10 ? '0' + value : String(value);
    }

    function formatDate(value) {
        if (!value) {
            return '';
        }
        var date = value instanceof Date ? value : new Date(value);
        if (isNaN(date.getTime())) {
            return String(value);
        }
        return pad(date.getDate()) + '.' + pad(date.getMonth() + 1) + '.' + date.getFullYear()
            + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes());
    }

    function buildPollUrl(afterId) {
        var customUrl = thread.getAttribute('data-messages-url');
        if (customUrl) {
            return customUrl + (customUrl.indexOf('?') >= 0 ? '&' : '?')
                + 'afterId=' + encodeURIComponent(String(afterId));
        }
        var threadKind = thread.getAttribute('data-thread') || 'user';
        if (threadKind === 'admin') {
            var conversationId = thread.getAttribute('data-conversation-id');
            if (conversationId) {
                return '/admin/chat/' + encodeURIComponent(conversationId)
                    + '/messages?afterId=' + encodeURIComponent(String(afterId));
            }
        }
        return '/lk/chat/messages?afterId=' + encodeURIComponent(String(afterId));
    }

    function collectInitialState() {
        maxId = 0;
        seenIds = new Set();
        var elements = messagesList.querySelectorAll('[data-message-id]');
        for (var i = 0; i < elements.length; i++) {
            var id = toNumber(elements[i].getAttribute('data-message-id'));
            if (id > 0) {
                seenIds.add(id);
                if (id > maxId) {
                    maxId = id;
                }
            }
        }
    }

    function roleModifier(role) {
        return role === 'ADMIN' ? 'chat-message--admin' : 'chat-message--user';
    }

    function authorLabel(role) {
        var threadKind = thread.getAttribute('data-thread') || 'user';
        if (threadKind === 'admin') {
            return role === 'ADMIN' ? 'Вы' : 'Пользователь';
        }
        return role === 'ADMIN' ? 'Мастер' : 'Вы';
    }

    function buildMessageElement(message) {
        var role = message.senderRole === 'ADMIN' ? 'ADMIN' : 'USER';

        var article = document.createElement('article');
        article.className = 'chat-message ' + roleModifier(role);
        article.setAttribute('data-message-id', String(message.id));
        article.setAttribute('data-message-role', role);

        var meta = document.createElement('div');
        meta.className = 'chat-message__meta';

        var author = document.createElement('span');
        author.className = 'chat-message__author';
        author.textContent = authorLabel(role);

        var time = document.createElement('time');
        time.className = 'chat-message__time';
        time.textContent = formatDate(message.createdAt);

        meta.appendChild(author);
        meta.appendChild(time);

        var body = document.createElement('p');
        body.className = 'chat-message__body';
        body.textContent = message.body == null ? '' : String(message.body);

        article.appendChild(meta);
        article.appendChild(body);
        return article;
    }

    function scrollToBottom() {
        if (messagesList) {
            messagesList.scrollTop = messagesList.scrollHeight;
        }
    }

    function appendMessages(messages) {
        if (!messages || !messages.length) {
            return false;
        }
        var added = false;
        messages.forEach(function (message) {
            if (!message || message.id == null) {
                return;
            }
            var id = toNumber(message.id);
            if (id <= 0 || seenIds.has(id)) {
                return;
            }
            seenIds.add(id);
            if (id > maxId) {
                maxId = id;
            }
            messagesList.appendChild(buildMessageElement(message));
            added = true;
        });
        if (added) {
            if (emptyState) {
                emptyState.classList.add('is-hidden');
            }
            scrollToBottom();
        }
        return added;
    }

    function poll() {
        if (polling || !thread || !messagesList) {
            return;
        }
        polling = true;
        var url = buildPollUrl(maxId);
        fetch(url, {
            method: 'GET',
            credentials: 'same-origin',
            headers: {
                'Accept': 'application/json',
                'X-Requested-With': 'XMLHttpRequest'
            }
        }).then(function (response) {
            if (!response.ok) {
                throw new Error('HTTP ' + response.status);
            }
            var contentType = response.headers.get('content-type') || '';
            if (contentType.indexOf('application/json') === -1) {
                throw new Error('Unexpected response content type');
            }
            return response.json();
        }).then(function (messages) {
            if (Array.isArray(messages)) {
                appendMessages(messages);
            }
        }).catch(function (error) {
            // Polling is best-effort: a failed request is retried on the next tick.
            if (window.console && typeof window.console.warn === 'function') {
                window.console.warn('Chat polling failed:', error);
            }
        }).finally(function () {
            polling = false;
        });
    }

    function init() {
        if (thread) {
            return;
        }
        thread = document.querySelector('[data-thread]');
        if (!thread) {
            return;
        }
        messagesList = thread.querySelector('[data-chat-messages]');
        if (!messagesList) {
            thread = null;
            return;
        }
        emptyState = thread.querySelector('[data-chat-empty]');
        collectInitialState();
        scrollToBottom();

        pollTimer = window.setInterval(function () {
            if (document.hidden) {
                return;
            }
            poll();
        }, POLL_INTERVAL);

        window.addEventListener('beforeunload', function () {
            if (pollTimer) {
                window.clearInterval(pollTimer);
                pollTimer = null;
            }
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }

    function reset() {
        if (pollTimer) {
            window.clearInterval(pollTimer);
            pollTimer = null;
        }
        polling = false;
        thread = null;
        messagesList = null;
        emptyState = null;
        seenIds = new Set();
        maxId = 0;
    }

    window.Chat = {
        init: init,
        reset: reset,
        poll: poll,
        appendMessages: appendMessages,
        collectInitialState: collectInitialState,
        formatDate: formatDate
    };
}(window, document));
