/* ============================================================
   ADMIN SELECT — кастомные выпадающие списки
   ============================================================ */

(function (window, $) {
    'use strict';

    if (!$) {
        return;
    }

    function closeAll() {
        $('[data-admin-select]').removeClass('is-open')
            .find('.admin-select__trigger').attr('aria-expanded', 'false');
    }

    function syncNative($root) {
        const $select = $root.find('select').first();
        const $selected = $select.find('option:selected');
        const value = $select.val();
        const label = value ? $selected.text().trim() : ($root.data('placeholder') || 'Выберите...');

        $root.find('[data-select-value]').text(label);
        $root.find('.admin-select__option').each(function () {
            const selected = String($(this).data('value')) === String(value);
            $(this).toggleClass('is-selected', selected)
                .attr('aria-selected', selected ? 'true' : 'false');
        });
    }

    function open($root) {
        closeAll();
        $root.addClass('is-open');
        $root.find('.admin-select__trigger').attr('aria-expanded', 'true');
    }

    function close($root) {
        $root.removeClass('is-open');
        $root.find('.admin-select__trigger').attr('aria-expanded', 'false');
    }

    $(document)
        .off('click.adminSelect')
        .on('click.adminSelect', '[data-admin-select] .admin-select__trigger', function (e) {
            e.preventDefault();
            const $root = $(this).closest('[data-admin-select]');
            if ($root.hasClass('is-open')) {
                close($root);
            } else {
                open($root);
            }
        })
        .on('click.adminSelect', '[data-admin-select] .admin-select__option', function (e) {
            e.preventDefault();
            const $root = $(this).closest('[data-admin-select]');
            const value = $(this).data('value');
            $root.find('select').val(String(value)).trigger('change');
            close($root);
        })
        .on('click.adminSelect', function (e) {
            if (!$(e.target).closest('[data-admin-select]').length) {
                closeAll();
            }
        })
        .on('change.adminSelect', '[data-admin-select] select', function () {
            syncNative($(this).closest('[data-admin-select]'));
        })
        .on('keydown.adminSelect', '[data-admin-select] .admin-select__trigger', function (e) {
            const $root = $(this).closest('[data-admin-select]');
            if (e.key === 'Enter' || e.key === ' ' || e.key === 'ArrowDown') {
                e.preventDefault();
                open($root);
                $root.find('.admin-select__option').first().trigger('focus');
            }
            if (e.key === 'Escape') {
                close($root);
            }
        })
        .on('keydown.adminSelect', '[data-admin-select] .admin-select__option', function (e) {
            const $root = $(this).closest('[data-admin-select]');
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                $(this).trigger('click');
            }
            if (e.key === 'Escape') {
                close($root);
                $root.find('.admin-select__trigger').trigger('focus');
            }
        });

    $(function () {
        $('[data-admin-select]').each(function () {
            $(this).find('.admin-select__option').attr('tabindex', '-1');
            syncNative($(this));
        });
    });
}(window, window.jQuery));
