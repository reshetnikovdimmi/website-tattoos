/* ============================================================
   MAIL MODULE - Почта, верификация, копирование
   ============================================================ */

(function(window) {
    'use strict';

    /**
     * Быстрая проверка: только коннект к SMTP (1-2 сек)
     * H2 FIX: убран первый showModalMessage
     */
    async function testSmtpConnection() {
        const form = document.querySelector('.settings-form');
        const containerSelector = form ? form.dataset.containerSelector : '.mail-settings';

        if (!form) {
            console.error('Форма не найдена');
            return;
        }

        const formData = new FormData(form);

        try {
            // H1 FIX: CSRF-токен для POST-запросов
            const csrfToken = $('meta[name="_csrf"]').attr('content');
            
            const response = await $.ajax({
                url: '/admin/mail/test-connection',
                type: 'POST',
                dataType: 'html',
                data: formData,
                processData: false,
                contentType: false,
                headers: {
                    'X-Requested-With': 'XMLHttpRequest',
                    'Accept': 'text/html',
                    ...(csrfToken ? { 'X-CSRF-TOKEN': csrfToken } : {})
                }
            });

            console.log('🔌 Connection test:', response);

            $(containerSelector).html(response);
            initMailSettings();

            // Читаем результат из скрытого div и показываем модалку
            setTimeout(() => {
                const resultDiv = document.getElementById('smtp-test-result');
                if (resultDiv) {
                    const success = resultDiv.dataset.success === 'true';
                    const error = resultDiv.dataset.error || '';

                    if (success) {
                        showModalMessage('✅ Соединение установлено');
                    } else {
                        showModalMessage('❌ ' + error);
                    }
                }
            }, 100);

        } catch (error) {
            console.error('❌ Connection test error:', error);
            if (window.ErrorModal) {
                window.ErrorModal.show(error, 'Не удалось проверить SMTP-соединение');
            } else {
                alert('Не удалось проверить SMTP-соединение');
            }
        }
    }

    /**
     * Копировать логи из панели
     */
    function copyLogs() {
        const output = document.getElementById('smtp-log-output');
        if (!output) return;
        navigator.clipboard.writeText(output.textContent).then(() => {
            showModalMessage('📋 Логи скопированы');
        });
    }

    /**
     * Очистить логи
     */
    function clearLogs() {
        const output = document.getElementById('smtp-log-output');
        const badge = document.getElementById('smtp-status-badge');
        const toolbar = document.querySelector('.smtp-log-toolbar');

        if (output) output.textContent = 'Нажмите «Проверить» или «Отправить тест», чтобы увидеть логи...';
        if (badge) badge.classList.add('is-hidden');
        if (toolbar) toolbar.classList.add('is-hidden');
    }

    /**
     * Отправить тестовое письмо
     * H4 FIX: проверка response перед вставкой
     */
    async function sendTestEmail() {
        const form = document.querySelector('.settings-form');
        const testEmailInput = document.getElementById('test-email');
        const testEmail = testEmailInput ? testEmailInput.value.trim() : '';

        const containerSelector = form ? form.dataset.containerSelector : '.mail-settings';

        if (!testEmail) {
            modals();
            $('.modal-body').html('<div class="alert alert-warning"><i class="fa fa-exclamation-triangle"></i> Укажите тестовый email</div>');
            testEmailInput && testEmailInput.focus();
            return;
        }

        const formData = new FormData(form);
        formData.append('testEmail', testEmail);

        try {
            // H1 FIX: CSRF-токен для POST-запросов
            const csrfToken = $('meta[name="_csrf"]').attr('content');
            
            const response = await $.ajax({
                url: '/admin/mail/test-send',
                type: 'POST',
                dataType: 'html',
                data: formData,
                processData: false,
                contentType: false,
                headers: {
                    'X-Requested-With': 'XMLHttpRequest',
                    'Accept': 'text/html',
                    ...(csrfToken ? { 'X-CSRF-TOKEN': csrfToken } : {})
                }
            });

            console.log('✉️ Send test response received');

            // H4 FIX: проверяем response перед вставкой
            if (response) {
                $(containerSelector).html(response);
                initMailSettings();
            }

            setTimeout(() => {
                const resultDiv = document.getElementById('smtp-test-result');
                if (resultDiv) {
                    const success = resultDiv.dataset.success === 'true';
                    const error = resultDiv.dataset.error || '';

                    if (success) {
                        showModalMessage('✅ Тестовое письмо отправлено');
                    } else {
                        showModalMessage('❌ ' + error);
                    }
                }
            }, 100);

        } catch (error) {
            console.error('❌ Send test error:', error);
            if (window.ErrorModal) {
                window.ErrorModal.show(error, 'Не удалось отправить тестовое письмо');
            } else {
                alert('Не удалось отправить тестовое письмо');
            }
        }
    }

    /**
     * Инициализация формы настроек почты:
     * - автосмена порта при смене SSL/TLS
     * - вызывать после каждой перезагрузки фрагмента
     */
    function initMailSettings() {
        const sslRadio = document.getElementById('mail-ssl');
        const tlsRadio = document.getElementById('mail-tls');
        const portInput = document.getElementById('mail-port');

        // Если мы не на странице настроек почты — выходим
        if (!sslRadio || !tlsRadio || !portInput) return;

        function updatePort() {
            if (sslRadio.checked) {
                portInput.value = 465;
            } else if (tlsRadio.checked) {
                portInput.value = 587;
            }
        }

        // Снимаем старые обработчики (чтобы не дублировать при повторном вызове)
        if (sslRadio._mailUpdatePort) {
            sslRadio.removeEventListener('change', sslRadio._mailUpdatePort);
        }
        if (tlsRadio._mailUpdatePort) {
            tlsRadio.removeEventListener('change', tlsRadio._mailUpdatePort);
        }

        // Вешаем заново
        sslRadio._mailUpdatePort = updatePort;
        tlsRadio._mailUpdatePort = updatePort;
        sslRadio.addEventListener('change', updatePort);
        tlsRadio.addEventListener('change', updatePort);

        // Устанавливаем правильный порт при инициализации
        updatePort();
    }

    /**
     * Показать/скрыть пароль SMTP.
     */
    function togglePasswordVisibility(inputId) {
        const input = document.getElementById(inputId);
        if (!input) return;
        const button = input.parentElement.querySelector('.toggle-password');
        const icon = button ? button.querySelector('i') : null;
        const show = input.type === 'password';
        input.type = show ? 'text' : 'password';
        if (icon) {
            icon.classList.toggle('fa-eye', !show);
            icon.classList.toggle('fa-eye-slash', show);
        }
    }

    /**
     * Сброс почтовых настроек к значениям по умолчанию.
     */
    function resetToDefault() {
        if (!window.confirm('Сбросить настройки почты по умолчанию?')) return;

        const csrfToken = $('meta[name="_csrf"]').attr('content');
        $.ajax({
            url: '/admin/mail/reset',
            type: 'POST',
            dataType: 'html',
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'Accept': 'text/html',
                ...(csrfToken ? {'X-CSRF-TOKEN': csrfToken} : {})
            },
            success: function (response) {
                $('.mail-settings').html(response);
                initMailSettings();
                showModalMessage('✅ Настройки сброшены');
            },
            error: function (xhr) {
                if (window.ErrorModal) {
                    window.ErrorModal.show(xhr, 'Не удалось сбросить настройки');
                } else {
                    alert('Не удалось сбросить настройки');
                }
            }
        });
    }

    /**
     * Показать/скрыть панель логов при клике на чекбокс "Отладка"
     */
    function toggleDebugPanel() {
        const debugCheckbox = document.getElementById('mail-debug');
        const logPanel = document.getElementById('smtp-log-panel');

        if (!debugCheckbox || !logPanel) return;

        logPanel.classList.toggle('is-hidden', !debugCheckbox.checked);
    }

    /**
     * Переключение вкладки сервиса
     */
    function switchServiceTab(serviceId) {
        document.querySelectorAll('.service-tab-content').forEach(function(el) {
            el.classList.remove('active');
        });
        document.querySelectorAll('.service-tab-btn').forEach(function(el) {
            el.classList.remove('active');
        });
        var tab = document.getElementById('tab-' + serviceId);
        if (tab) tab.classList.add('active');
        var btn = document.querySelector('.service-tab-btn[data-tab="' + serviceId + '"]');
        if (btn) btn.classList.add('active');
    }

    /**
     * Копирование в буфер обмена
     */
    function copyToClipboard(text, btn) {
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(text).then(function() {
                showCopied(btn);
            }).catch(function() {
                fallbackCopy(text, btn);
            });
        } else {
            fallbackCopy(text, btn);
        }
    }

    function showCopied(btn) {
        var original = btn.innerHTML;
        btn.innerHTML = '<i class="fa fa-check"></i> Готово';
        btn.classList.add('copied');
        setTimeout(function() {
            btn.innerHTML = original;
            btn.classList.remove('copied');
        }, 2000);
    }

    function fallbackCopy(text, btn) {
        var textarea = document.createElement('textarea');
        textarea.value = text;
        textarea.style.position = 'fixed';
        textarea.style.opacity = '0';
        document.body.appendChild(textarea);
        textarea.select();
        try {
            document.execCommand('copy');
            showCopied(btn);
        } catch (err) {
            console.error('Copy failed', err);
        }
        document.body.removeChild(textarea);
    }

    /**
     * Подсказка под полем кода в зависимости от поисковой системы.
     */
    function updateVerificationHint(engine) {
        var hint = document.getElementById('value-hint');
        if (!hint) {
            return;
        }
        if (engine === 'YANDEX') {
            hint.textContent = 'Код из Яндекс.Вебмастера: мета-тег, HTML-файл или DNS-запись.';
        } else if (engine === 'GOOGLE') {
            hint.textContent = 'Код из Google Search Console: мета-тег или HTML-файл.';
        } else {
            hint.textContent = 'Код можно получить в панели Яндекс.Вебмастер или Google Search Console';
        }
    }

    /**
     * Обновление полей верификации
     */
    function updateVerificationFields() {
        var methodEl = document.getElementById('ver-method');
        if (!methodEl) return; // фрагмент ещё не загружен — выходим

        var method = methodEl.value;
        var meta = document.getElementById('meta-instruction');
        var html = document.getElementById('html-instruction');
        var dns = document.getElementById('dns-instruction');
        var preview = document.getElementById('html-preview');

        // Скрываем все (если они есть)
        if (meta) meta.classList.add('is-hidden');
        if (html) html.classList.add('is-hidden');
        if (dns) dns.classList.add('is-hidden');
        if (preview) preview.classList.add('is-hidden');

        // Показываем нужную
        if (method === 'META_TAG' && meta) {
            meta.classList.remove('is-hidden');
        } else if (method === 'HTML_FILE') {
            if (html) html.classList.remove('is-hidden');
            if (preview) preview.classList.remove('is-hidden');
            updateHtmlPreview();
        } else if (method === 'DNS' && dns) {
            dns.classList.remove('is-hidden');
        }
    }

    /**
     * Переключает активность записи верификации (вкл/выкл)
     * @param {HTMLElement} btn — кнопка, на которую нажали
     * @param {number} id — ID записи в БД
     */
    function toggleVerification(btn, id) {
        // Находим контейнер, в котором лежит список
        var container = document.querySelector('.verification-section')
                     || document.querySelector('.verification-list')
                     || btn.closest('.card-body');

        if (!container) {
            console.error('Контейнер верификации не найден');
            return;
        }

        btn.disabled = true;

        // H1 FIX: CSRF-токен для fetch-запросов
        const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
        
        fetch('/admin/verification/toggle/' + id, {
            method: 'POST',
            headers: csrfToken ? { 'X-CSRF-TOKEN': csrfToken, 'Content-Type': 'application/x-www-form-urlencoded' } : {}
        })
        .then(function(response) {
            if (!response.ok) throw new Error('Ошибка сервера: ' + response.status);
            return response.text();
        })
        .then(function(html) {
            // Заменяем содержимое контейнера на новый фрагмент от сервера
            container.innerHTML = html;
        })
        .catch(function(err) {
            console.error('Toggle error:', err);
            alert('Не удалось изменить статус: ' + err.message);
            btn.disabled = false;
        });
    }

    // Экспорт в глобальную область
    window.MailModule = {
        testSmtpConnection: testSmtpConnection,
        copyLogs: copyLogs,
        clearLogs: clearLogs,
        sendTestEmail: sendTestEmail,
        initMailSettings: initMailSettings,
        toggleDebugPanel: toggleDebugPanel,
        togglePasswordVisibility: togglePasswordVisibility,
        resetToDefault: resetToDefault,
        switchServiceTab: switchServiceTab,
        copyToClipboard: copyToClipboard,
        updateVerificationHint: updateVerificationHint,
        updateVerificationFields: updateVerificationFields,
        toggleVerification: toggleVerification
    };

    // Глобальные функции для HTML onclick
    window.testSmtpConnection = testSmtpConnection;
    window.copyLogs = copyLogs;
    window.clearLogs = clearLogs;
    window.sendTestEmail = sendTestEmail;
    window.initMailSettings = initMailSettings;
    window.toggleDebugPanel = toggleDebugPanel;
    window.togglePasswordVisibility = togglePasswordVisibility;
    window.resetToDefault = resetToDefault;
    window.switchServiceTab = switchServiceTab;
    window.copyToClipboard = copyToClipboard;
    window.updateVerificationHint = updateVerificationHint;
    window.updateVerificationFields = updateVerificationFields;
    window.toggleVerification = toggleVerification;
})(window);
