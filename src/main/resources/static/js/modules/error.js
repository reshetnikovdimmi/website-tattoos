/**
 * Единое отображение ошибок AJAX в модальном окне.
 * Никогда не вставляет сырой responseText в DOM: сначала извлекает
 * data-error-message / responseJSON.message, затем экранирует текст.
 */
(function(window, $) {
    'use strict';

    if (!$) return;

    function parseFragment(html) {
        var $doc = $('<div>').html(html || '');
        var message = $doc.find('[data-error-message]').first().text().trim();
        var fields = [];
        $doc.find('[data-error-field]').each(function() {
            var text = $(this).text().trim();
            if (text) fields.push(text);
        });
        return { message: message, fields: fields };
    }

    function extract(xhr, fallback) {
        xhr = xhr || {};
        var message = '';
        var fields = [];

        if (xhr.responseJSON) {
            message = xhr.responseJSON.message || xhr.responseJSON.error || '';
            if (xhr.responseJSON.errors && typeof xhr.responseJSON.errors === 'object') {
                Object.keys(xhr.responseJSON.errors).forEach(function(key) {
                    fields.push(key + ': ' + xhr.responseJSON.errors[key]);
                });
            }
        }

        var text = xhr.responseText || '';
        if (!message && text.indexOf('data-error-message') >= 0) {
            var parsed = parseFragment(text);
            message = parsed.message;
            fields = fields.concat(parsed.fields);
        }

        if (!message && text && text.charAt(0) !== '<') {
            message = text.trim().slice(0, 500);
        }

        if (!message) {
            message = xhr.status ? 'Ошибка ' + xhr.status : (xhr.statusText || '');
        }
        if (!message) {
            message = fallback || 'Не удалось выполнить операцию';
        }

        return { message: message, fields: fields };
    }

    function render(info) {
        var $modal = $('#myModal');
        if (!$modal.length) {
            window.alert(info.message);
            return;
        }

        var $body = $modal.find('.modal-body').empty();
        var $alert = $('<div>').addClass('alert alert-danger mb-0').attr('role', 'alert');
        $('<h5>').addClass('alert-heading').text('Ошибка').appendTo($alert);
        $('<p>').addClass('mb-2').attr('data-error-message', '').text(info.message).appendTo($alert);

        if (info.fields && info.fields.length) {
            var $list = $('<ul>').addClass('mb-2').appendTo($alert);
            info.fields.forEach(function(field) {
                $('<li>').attr('data-error-field', '').text(field).appendTo($list);
            });
        }

        $alert.appendTo($body);
        $modal.modal('show');
        $modal.one('shown.bs.modal', function() {
            $modal.find('[data-dismiss="modal"]').first().trigger('focus');
        });
    }

    function show(xhr, fallback) {
        render(extract(xhr, fallback));
    }

    function showFragment(html, fallback) {
        var parsed = parseFragment(html);
        render({
            message: parsed.message || fallback || 'Не удалось выполнить операцию',
            fields: parsed.fields
        });
    }

    window.ErrorModal = {
        show: show,
        showFragment: showFragment,
        extract: extract
    };
})(window, window.jQuery);
