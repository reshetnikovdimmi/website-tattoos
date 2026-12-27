(function (window, document) {
    'use strict';
    var $ = window.jQuery;
    if (!$) return;

    function csrfToken() {
        return $('meta[name="_csrf"]').attr('content') || '';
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
        $('#admin-bm-status').val(data.status || 'PENDING');
        $('#admin-bm-admin-comment').val(data.adminComment || '');
        $('#admin-bm-delete').attr('data-booking-id', data.bookingId);
        $('#adminBookingManageForm').attr('action', '/admin/schedule/bookings/' + data.bookingId + '/status');
        showModalError('');
        $('#adminBookingManageModal').modal('show');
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
                $('#adminBookingManageModal').modal('hide');
                $('#adminTabContent').html(html);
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
                $('#adminBookingManageModal').modal('hide');
                $('#adminTabContent').html(html);
            },
            error: function () {
                showModalError('Не удалось удалить запись');
            }
        });
    });
})(window, document);
