/* ============================================================
   CUSTOM CONTROLS — единые выпадающие списки и степперы
   ============================================================ */
(function (window, document, $) {
    'use strict';
    if (!$) return;

    var enhancing = false;

    function closeAll($except) {
        $('[data-custom-select]').not($except || []).removeClass('is-open')
            .find('.admin-select__trigger').attr('aria-expanded', 'false');
    }

    function selectedLabel(select) {
        var selected = select.options[select.selectedIndex];
        if (selected) return selected.textContent.trim();
        return select.options.length ? select.options[0].textContent.trim() : 'Выберите...';
    }

    function syncSelect(select) {
        var $wrapper = $(select).closest('[data-custom-select]');
        if (!$wrapper.length) return;
        var $trigger = $wrapper.find('.admin-select__trigger');
        $trigger.find('[data-select-value]').text(selectedLabel(select));
        $trigger.prop('disabled', select.disabled);
        $wrapper.find('.admin-select__option').each(function () {
            var selected = String($(this).data('value')) === String(select.value);
            $(this).toggleClass('is-selected', selected)
                .attr('aria-selected', selected ? 'true' : 'false');
        });
    }

    function buildMenu(select) {
        var $wrapper = $(select).closest('[data-custom-select]');
        if (!$wrapper.length) return;
        var $menu = $wrapper.find('.admin-select__menu').empty();
        Array.prototype.forEach.call(select.options, function (option) {
            var $item = $('<li class="admin-select__option" role="option"></li>')
                .attr('data-value', option.value)
                .attr('tabindex', '-1')
                .text(option.textContent.trim());
            $menu.append($item);
        });
        syncSelect(select);
    }

    function enhanceSelect(select) {
        if (!select || select.tagName !== 'SELECT') return;
        if (select.multiple || select.dataset.noCustomSelect !== undefined) return;
        if (select.closest('[data-admin-select], [data-custom-select]')) return;
        if (select.classList.contains('admin-select__native')) return;

        var $select = $(select);
        var placeholder = select.options.length && !select.options[0].value
            ? select.options[0].textContent.trim() : 'Выберите...';
        var $wrapper = $('<div class="admin-select custom-select" data-custom-select></div>')
            .attr('data-placeholder', placeholder);
        var $trigger = $('<button type="button" class="admin-select__trigger" aria-haspopup="listbox" aria-expanded="false">' +
            '<span data-select-value></span><i class="fa fa-chevron-down" aria-hidden="true"></i></button>');
        var $menu = $('<ul class="admin-select__menu" role="listbox"></ul>');
        $select.before($wrapper);
        $wrapper.append($trigger).append($menu).append($select);
        $select.addClass('admin-select__native').attr('aria-hidden', 'true');
        buildMenu(select);
    }

    function parseTime(value) {
        var match = /^(\d{1,2}):(\d{2})/.exec(value || '');
        if (!match) return null;
        var hours = parseInt(match[1], 10);
        var minutes = parseInt(match[2], 10);
        if (isNaN(hours) || isNaN(minutes)) return null;
        return hours * 60 + minutes;
    }

    function formatTime(total) {
        total = ((total % 1440) + 1440) % 1440;
        var hours = Math.floor(total / 60);
        var minutes = total % 60;
        return (hours < 10 ? '0' : '') + hours + ':' + (minutes < 10 ? '0' : '') + minutes;
    }

    function stepValue(input, direction) {
        if (input.type === 'time') {
            var current = parseTime(input.value);
            if (current === null) current = 10 * 60;
            input.value = formatTime(current + direction * 30);
        } else {
            var step = parseFloat(input.step) || 1;
            var min = input.min !== '' ? parseFloat(input.min) : null;
            var max = input.max !== '' ? parseFloat(input.max) : null;
            var value = parseFloat(input.value);
            if (isNaN(value)) value = min !== null ? min : 0;
            var next = value + direction * step;
            if (min !== null && next < min) next = min;
            if (max !== null && next > max) next = max;
            input.value = String(next);
        }
        input.dispatchEvent(new Event('input', { bubbles: true }));
        input.dispatchEvent(new Event('change', { bubbles: true }));
    }

    function enhanceStepper(input) {
        if (!input || (input.type !== 'number' && input.type !== 'time')) return;
        if (input.dataset.noCustomStepper !== undefined) return;
        if (input.closest('[data-custom-stepper]')) return;

        var $input = $(input);
        var $wrapper = $('<span class="custom-stepper" data-custom-stepper></span>');
        $input.before($wrapper);
        $wrapper.append($input);
        $wrapper.append(
            '<span class="custom-stepper__controls">' +
            '<button type="button" class="custom-stepper__btn custom-stepper__btn--up" aria-label="Увеличить">+</button>' +
            '<button type="button" class="custom-stepper__btn custom-stepper__btn--down" aria-label="Уменьшить">−</button>' +
            '</span>'
        );
    }

    function enhanceAll(root) {
        if (enhancing) return;
        enhancing = true;
        try {
            var scope = root && root.querySelectorAll ? root : document;
            var selects = [];
            if (scope.matches && scope.matches('select')) selects.push(scope);
            selects = selects.concat(Array.prototype.slice.call(scope.querySelectorAll('select')));
            selects.forEach(enhanceSelect);

            var inputs = [];
            if (scope.matches && scope.matches('input[type="number"], input[type="time"]')) inputs.push(scope);
            inputs = inputs.concat(Array.prototype.slice.call(scope.querySelectorAll('input[type="number"], input[type="time"]')));
            inputs.forEach(enhanceStepper);
        } finally {
            enhancing = false;
        }
    }

    $(document)
        .on('click.customControls', '[data-custom-select] .admin-select__trigger', function (e) {
            e.preventDefault();
            var $root = $(this).closest('[data-custom-select]');
            if ($root.hasClass('is-open')) {
                $root.removeClass('is-open').find('.admin-select__trigger').attr('aria-expanded', 'false');
            } else {
                closeAll($root);
                $root.addClass('is-open').find('.admin-select__trigger').attr('aria-expanded', 'true');
            }
        })
        .on('click.customControls', '[data-custom-select] .admin-select__option', function (e) {
            e.preventDefault();
            var $root = $(this).closest('[data-custom-select]');
            var select = $root.find('select').first()[0];
            if (select) {
                select.value = String($(this).attr('data-value'));
                select.dispatchEvent(new Event('change', { bubbles: true }));
            }
            $root.removeClass('is-open').find('.admin-select__trigger').attr('aria-expanded', 'false');
        })
        .on('click.customControls', function (e) {
            if (!$(e.target).closest('[data-custom-select]').length) closeAll();
        })
        .on('change.customControls', '[data-custom-select] select', function () {
            syncSelect(this);
        })
        .on('keydown.customControls', '[data-custom-select] .admin-select__trigger', function (e) {
            if (e.key === 'Enter' || e.key === ' ' || e.key === 'ArrowDown') {
                e.preventDefault();
                $(this).trigger('click');
            }
            if (e.key === 'Escape') closeAll();
        })
        .on('click.customControls', '.custom-stepper__btn', function (e) {
            e.preventDefault();
            var $button = $(this);
            var $input = $button.closest('[data-custom-stepper]').find('input').first();
            stepValue($input[0], $button.hasClass('custom-stepper__btn--up') ? 1 : -1);
        });

    $(function () {
        enhanceAll(document);
        if (window.MutationObserver) {
            var scheduled = false;
            var observer = new MutationObserver(function (mutations) {
                var needsRebuild = false;
                var needsEnhance = false;
                mutations.forEach(function (mutation) {
                    if (mutation.type === 'childList') {
                        if (mutation.target && mutation.target.tagName === 'SELECT') {
                            needsRebuild = true;
                        } else if (mutation.addedNodes.length) {
                            needsEnhance = true;
                        }
                    }
                });
                if (needsRebuild) {
                    $('[data-custom-select] select').each(function () {
                        buildMenu(this);
                    });
                }
                if (needsEnhance && !scheduled) {
                    scheduled = true;
                    window.requestAnimationFrame(function () {
                        scheduled = false;
                        enhanceAll(document);
                    });
                }
            });
            observer.observe(document.body, { childList: true, subtree: true });
        }
    });

    window.CustomControls = { refresh: function () { enhanceAll(document); } };
})(window, document, window.jQuery);
