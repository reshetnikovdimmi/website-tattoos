(function (window, document) {
    'use strict';
    var $ = window.jQuery;
    if (!$) return;

    function csrfToken() {
        return $('meta[name="_csrf"]').attr('content') || '';
    }

    function finishModal(modalSelector, html) {
        var $modal = $(modalSelector);
        var applied = false;
        function apply() {
            if (applied) return;
            applied = true;
            $('#adminTabContent').html(html);
            $('.modal-backdrop').remove();
            $('body').removeClass('modal-open').css('padding-right', '');
        }
        if ($modal.length && $modal.hasClass('show')) {
            $modal.one('hidden.bs.modal', apply);
            $modal.modal('hide');
            setTimeout(apply, 500);
        } else {
            apply();
        }
    }

    function showCreateError(message) {
        var $error = $('#admin-bc-error');
        if (message) {
            $error.text(message).removeClass('is-hidden');
        } else {
            $error.addClass('is-hidden').text('');
        }
    }

    function showModalError(message) {
        var $error = $('#admin-bm-error');
        if (message) {
            $error.text(message).removeClass('is-hidden');
        } else {
            $error.addClass('is-hidden').text('');
        }
    }

    $(document).on('click', '.admin-schedule-slot', function () {
        var data = $(this).data();
        $('#admin-bm-client').text(data.client || '');
        $('#admin-bm-login').text(data.login ? '(' + data.login + ')' : '');
        $('#admin-bm-service').text(data.service || '');
        $('#admin-bm-phone').text(data.phone || '—');
        $('#admin-bm-email').text(data.email || '—');
        $('#admin-bm-comment-client').text(data.comment || '—');
        $('#admin-bm-duration').val(data.duration || '');
        $('#admin-bm-status').val(data.status || 'PENDING').trigger('change');
        $('#admin-bm-admin-comment').val(data.adminComment || '');
        $('#admin-bm-delete').attr('data-booking-id', data.bookingId);
        $('#adminBookingManageForm').attr('action', '/admin/schedule/bookings/' + data.bookingId + '/status');
        showModalError('');
        $('#adminBookingManageModal').modal('show');
    });

    $(document).on('click', '.admin-schedule-add', function () {
        var data = $(this).data();
        $('#admin-bc-date').val(data.date || '');
        $('#admin-bc-start').val(data.start || '');
        $('#admin-bc-slot').text((data.date || '') + ' ' + (data.start || ''));
        $('#admin-bc-name').val('');
        $('#admin-bc-phone').val('');
        $('#admin-bc-email').val('');
        $('#admin-bc-comment').val('');
        $('#admin-bc-service').val('').trigger('change');
        $('#admin-bc-user').val('').trigger('change');
        showCreateError('');
        $('#adminBookingCreateModal').modal('show');
    });

    $(document).on('change', '#admin-bc-user', function () {
        var $option = $(this).find('option:selected');
        if (!this.value) return;
        $('#admin-bc-name').val($option.data('name') || this.value);
        $('#admin-bc-email').val($option.data('email') || '');
    });

    $(document).on('submit', '#adminBookingCreateForm', function (event) {
        event.preventDefault();
        var form = this;
        $.ajax({
            url: $(form).attr('action'),
            type: 'POST',
            data: new FormData(form),
            processData: false,
            contentType: false,
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'X-CSRF-TOKEN': csrfToken()
            },
            success: function (html) {
                var $response = $('<div>').html(html);
                var $error = $response.find('.booking-alert--error')
                    .not('.is-hidden')
                    .filter(function () { return $(this).text().trim().length > 0; });
                if ($error.length) {
                    showCreateError($error.first().text().trim());
                    return;
                }
                finishModal('#adminBookingCreateModal', html);
            },
            error: function () {
                showCreateError('Не удалось создать запись');
            }
        });
    });

    $(document).on('submit', '#adminBookingManageForm', function (event) {
        event.preventDefault();
        var form = this;
        $.ajax({
            url: $(form).attr('action'),
            type: 'POST',
            data: new FormData(form),
            processData: false,
            contentType: false,
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'X-CSRF-TOKEN': csrfToken()
            },
            success: function (html) {
                finishModal('#adminBookingManageModal', html);
            },
            error: function () {
                showModalError('Не удалось сохранить статус');
            }
        });
    });

    $(document).on('click', '#admin-bm-delete', function () {
        if (!window.confirm('Удалить запись?')) return;
        var id = $(this).attr('data-booking-id');
        if (!id) return;
        var form = document.getElementById('adminBookingManageForm');
        $.ajax({
            url: '/admin/schedule/bookings/' + id + '/delete',
            type: 'POST',
            data: new FormData(form),
            processData: false,
            contentType: false,
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'X-CSRF-TOKEN': csrfToken()
            },
            success: function (html) {
                finishModal('#adminBookingManageModal', html);
            },
            error: function () {
                showModalError('Не удалось удалить запись');
            }
        });
    });
})(window, document);
