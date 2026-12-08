/* ============================================================
   FORMS MODULE - Формы и модалки
   ============================================================ */

(function(window) {
    'use strict';

    /**
     * Получить информацию о фрагменте из формы
     */
    function getFragmentInfo(form) {
        // 1. data-атрибуты
        if (form.dataset.fragmentName && form.dataset.containerSelector) {
            return {
                fragmentName: form.dataset.fragmentName,
                containerSelector: form.dataset.containerSelector
            };
        }

        // 2. data-fragment с разделителем
        if (form.dataset.fragment && form.dataset.fragment.includes('|')) {
            const [fragmentName, containerSelector] = form.dataset.fragment.split('|');
            return { fragmentName, containerSelector };
        }

        // 3. Автоматический поиск
        let fragmentName = null;
        let containerSelector = null;
        let parent = form.parentElement;

        while (parent && parent !== document.body) {
            if (parent.hasAttribute('th:fragment')) {
                fragmentName = parent.getAttribute('th:fragment');
                const container = form.closest('[class*="-import"]');
                if (container) {
                    const classes = container.className.split(' ');
                    containerSelector = '.' + classes.find(c => c.includes('-import'));
                }
                break;
            }
            parent = parent.parentElement;
        }

        return { fragmentName, containerSelector };
    }

    /**
     * Отправка формы
     * C1 FIX: event.target.id вместо event.currentTarget.id
     */
    async function submitForm(event) {
        event.preventDefault();
        const form = event.currentTarget;
        if (!form) {
            console.error('Форма не найдена');
            return;
        }

        const formAction = form.action;
        const button = form.querySelector('button[type="submit"]');
        if (!button) {
            console.error('Кнопка submit не найдена');
            return;
        }
        const inputs = form.querySelectorAll('input, textarea');
        const originalText = button.textContent;

        const { fragmentName, containerSelector } = getFragmentInfo(form);

        // Режим редактирования
        if (button.textContent.trim().toLowerCase() === 'изменить') {
            inputs.forEach(input => input.disabled = false);
            button.textContent = 'Сохранить';
            form.classList.add('active');
            $(button).html('<i class="fa fa-save"></i> ' + button.textContent);
            return;
        }

        const formData = new FormData(form);
        if (fragmentName) {
            formData.append('fragment', fragmentName);
        }

        // C1 FIX: используем event.target.id (кнопка), а не event.currentTarget.id (форма)
        if (event.target.id) {
            formData.append('id', event.target.id);
        }

        button.disabled = true;
        button.textContent = 'Сохранение...';

        try {
            // H1 FIX: CSRF-токен для POST-запросов форм
            const csrfToken = $('meta[name="_csrf"]').attr('content');
            
            const response = await $.ajax({
                url: formAction,
                dataType: 'html',
                cache: false,
                contentType: false,
                processData: false,
                data: formData,
                type: 'POST',
                headers: {
                    'X-Requested-With': 'XMLHttpRequest',
                    'Accept': 'text/html',
                    ...(csrfToken ? { 'X-CSRF-TOKEN': csrfToken } : {})
                }
            });

            console.log('✅ Ответ получен');

            // Сервер может вернуть фрагмент ошибки с HTTP 200 (например, старый endpoint).
            if (typeof response === 'string' && response.includes('data-error-message')) {
                if (window.ErrorModal) {
                    window.ErrorModal.showFragment(response, 'Не удалось сохранить изменения');
                }
                button.textContent = originalText;
                button.disabled = false;
                return;
            }

            showModalMessage('✅ Успешно сохранено');

            if (response && containerSelector && $(containerSelector).length) {
                $(containerSelector).html(response);
                if (typeof window.reinitSetBg === 'function') {
                    window.reinitSetBg();
                }
                if (typeof window.reinitAfterFragmentUpdate === 'function') {
                    window.reinitAfterFragmentUpdate(containerSelector);
                }
            }

            refreshLinkedFragment(form);

            button.textContent = 'Изменить';
            inputs.forEach(input => input.disabled = true);
            button.disabled = false;
            form.classList.remove('active');
            $(button).html('<i class="fa fa-save"></i> ' + button.textContent);

        } catch (error) {
            console.error('❌ Ошибка:', error);
            if (window.ErrorModal) {
                window.ErrorModal.show(error, 'Не удалось сохранить изменения');
            } else {
                alert('Не удалось сохранить изменения');
            }
            button.textContent = originalText;
            button.disabled = false;
        }
    }

    /**
     * Обновить связанный фрагмент после сохранения формы.
     * Например, контакты меняют текст футера без перезагрузки страницы.
     */
    function refreshLinkedFragment(form) {
        const selector = form.dataset.refreshSelector;
        const url = form.dataset.refreshUrl;
        if (!selector || !url || !$(selector).length) {
            return;
        }
        $.get(url, function (html) {
            $(selector).html(html);
            if (typeof window.reinitSetBg === 'function') {
                window.reinitSetBg();
            }
        });
    }

    /**
     * Показать сообщение в модалке
     */
    function showModalMessage(message, type = 'success') {
        console.log('📢 Сообщение:', message);
        const modal = $('#myModal');
        if (!modal.length) {
            alert(message);
            return;
        }

        const modalBody = modal.find('.modal-body');
        modalBody.empty();

        const icon = type === 'success' ? '✅' : '❌';
        const messageClass = type === 'success' ? 'text-success' : 'text-danger';
        const $wrapper = $('<div>').css({textAlign: 'center', padding: '10px'});
        $('<div>').css({fontSize: '48px', marginBottom: '10px'}).text(icon).appendTo($wrapper);
        $('<p>').addClass(messageClass).css({margin: '0', fontSize: '16px'}).text(message).appendTo($wrapper);
        modalBody.append($wrapper);

        modal.modal('show');
        setTimeout(() => {
            if (modal.hasClass('show')) modal.modal('hide');
        }, 3000);
    }

    /**
     * Открыть модалку
     * C3 FIX: off().on() вместо on() для предотвращения дублирования обработчиков
     */
    function modals() {
        $('#myModal').modal("show");
        $('.close, .btn-secondary').off('click').on('click', function() {
            $('#myModal').modal('hide');
        });
        $('.btn-primary').attr('disabled', true);
    }

    // Экспорт в глобальную область
    window.FormsModule = {
        submitForm: submitForm,
        getFragmentInfo: getFragmentInfo,
        showModalMessage: showModalMessage,
        modals: modals
    };

    // Глобальные функции для HTML onsubmit/onclick
    window.submitForm = submitForm;
    window.getFragmentInfo = getFragmentInfo;
    window.showModalMessage = showModalMessage;
    window.modals = modals;
})(window);
