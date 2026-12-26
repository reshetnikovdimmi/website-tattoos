
/*------------------
     User info
--------------------*/
$('#info').click(function(e) {
    resetChatPolling();
    showContentHeader();
    $.get('/user-info', {}, function(data) {
        $(".content-body").html(data);

    });
});
$('#profile-editing').click(function(e) {
    resetChatPolling();
    showContentHeader();
    $.get('/profile-editing', {}, function(data) {
        $(".content-body").html(data);

    });
});
$('#user-tattoos').click(function(e) {
    resetChatPolling();
    showContentHeader();
    $.get('/user-tattoos', {}, function(data) {
        $(".content-body").html(data);

    });
});

function showContentHeader() {
    $('.lk-content .content-header').removeClass('is-hidden');
}

function hideContentHeader() {
    $('.lk-content .content-header').addClass('is-hidden');
}

function resetChatPolling() {
    if (window.Chat && typeof window.Chat.reset === 'function') {
        window.Chat.reset();
    }
}

function loadChatFragment() {
    resetChatPolling();
    hideContentHeader();
    $.get('/lk/chat', {}, function(data) {
        $(".content-body").html(data);
        if (window.Chat && typeof window.Chat.init === 'function') {
            window.Chat.init();
        }
    });
}

$('#user-chat').click(function(e) {
    e.preventDefault();
    loadChatFragment();
});

function loadAjaxFragment(url, selector) {
    resetChatPolling();
    hideContentHeader();
    $.get(url, {}, function(data) {
        $(".content-body").html(data);
    });
}

$('#user-bookings').click(function(e) {
    e.preventDefault();
    loadAjaxFragment('/lk/bookings');
});

$('#user-schedule').click(function(e) {
    e.preventDefault();
    loadAjaxFragment('/lk/schedule');
});

$(document).on('click', '.lk-schedule-cell--free', function() {
    var date = $(this).data('date');
    var start = $(this).data('start');
    if (!date || !start) return;
    $('#lk-booking-date').val(date);
    $('#lk-booking-start').val(start);
    $('#lk-booking-week').val($(this).closest('.lk-schedule-fragment').find('.lk-schedule-range').data('week') || '');
    $('#lk-booking-slot-label').text(date + ' ' + start);
    $('#lk-booking-modal-error').addClass('is-hidden').text('');
    $('#lkScheduleBookingModal').modal('show');
});

$(document).on('submit', '.lk-schedule-booking-form', function(e) {
    e.preventDefault();
    var form = this;
    $.ajax({
        url: form.action,
        type: 'POST',
        data: new FormData(form),
        processData: false,
        contentType: false,
        headers: {
            'X-Requested-With': 'XMLHttpRequest',
            ...lkCsrfHeaders()
        },
        success: function(response) {
            var $response = $('<div>').html(response);
            var $error = $response.find('.booking-alert--error');
            if ($error.length) {
                $('#lk-booking-modal-error').text($error.text().trim()).removeClass('is-hidden');
                return;
            }
            $('#lkScheduleBookingModal').modal('hide');
            $('.content-body').html(response);
            if (window.Chat && typeof window.Chat.reset === 'function') {
                window.Chat.reset();
            }
        },
        error: function(xhr) {
            if (window.ErrorModal) {
                window.ErrorModal.show(xhr, 'Не удалось записаться');
            } else {
                alert('Не удалось записаться');
            }
        }
    });
});

$(function() {
    var tab = new URLSearchParams(window.location.search).get('tab');
    if (tab === 'chat') {
        loadChatFragment();
    } else if (tab === 'bookings') {
        loadAjaxFragment('/lk/bookings');
    } else if (tab === 'schedule') {
        var week = new URLSearchParams(window.location.search).get('week');
        loadAjaxFragment('/lk/schedule' + (week ? '?week=' + encodeURIComponent(week) : ''));
    }
});

function updateAvatar(input, targetImage) {
console.log("load image");
    if (input.files && input.files[0]) {
        var reader = new FileReader();
        reader.onload = function(e) {
            targetImage.src = e.target.result;
            const avatar = document.getElementById('avatar');
            avatar.src = e.target.result;
        };
        reader.readAsDataURL(input.files[0]);
    }
}

function handleAdminImageUpload(input) {
    const previewImage = document.getElementById('adminPreviewImage');
    const placeholder = document.getElementById('adminPlaceholder');

    if (!input.files || !input.files[0] || !previewImage || !placeholder) {
        return;
    }

    const file = input.files[0];
    if (!file.type.match('image.*')) {
        input.value = '';
        if (typeof window.showModalMessage === 'function') {
            window.showModalMessage('Выберите файл изображения', 'error');
        }
        return;
    }
    if (file.size > 10 * 1024 * 1024) {
        input.value = '';
        if (typeof window.showModalMessage === 'function') {
            window.showModalMessage('Файл больше 10MB', 'error');
        }
        return;
    }

    const reader = new FileReader();
    reader.onload = function (e) {
        previewImage.src = e.target.result;
        previewImage.style.display = 'block';
        placeholder.style.display = 'none';
    };
    reader.readAsDataURL(file);
}

function resetPreview() {
    const previewImage = document.getElementById('adminPreviewImage');
    const placeholder = document.getElementById('adminPlaceholder');
    const fileInput = document.getElementById('adminFileInput');

    if (previewImage) {
        previewImage.src = '#';
        previewImage.style.display = 'none';
    }
    if (placeholder) {
        placeholder.style.display = 'flex';
    }
    if (fileInput) {
        fileInput.value = '';
    }
}
/*------------------
  Удаление татуировок и отзывов
--------------------*/
function lkCsrfHeaders() {
    const token = $('meta[name="_csrf"]').attr('content');
    return token ? { 'X-CSRF-TOKEN': token } : {};
}

function deleteCabinetItem(id, url, containerSelector, itemLabel) {
    if (!window.confirm('Удалить ' + itemLabel + '?')) {
        return;
    }

    $.ajax({
        url: url + '/' + id,
        type: 'POST',
        headers: {
            'X-Requested-With': 'XMLHttpRequest',
            ...lkCsrfHeaders()
        },
        success: function (response) {
            if (typeof response === 'string' && response.includes('data-error-message')) {
                if (window.ErrorModal) {
                    window.ErrorModal.showFragment(response, 'Не удалось удалить запись');
                }
                return;
            }

            const $container = $(containerSelector);
            if ($container.length) {
                $container.replaceWith(response);
            }
            if (typeof window.reinitAfterFragmentUpdate === 'function') {
                window.reinitAfterFragmentUpdate('.content-body');
            }
            if (typeof window.showModalMessage === 'function') {
                window.showModalMessage('Запись удалена', 'success');
            }
        },
        error: function (xhr) {
            if (window.ErrorModal) {
                window.ErrorModal.show(xhr, 'Не удалось удалить запись');
            }
        }
    });
}

function deleteTattoo(id) {
    deleteCabinetItem(id, '/lk/tattoos/delete', '.tattoos-reviews', 'татуировку');
}

function deleteReview(id) {
    deleteCabinetItem(id, '/lk/reviews/delete', '.reviews-fragment', 'отзыв');
}

window.deleteTattoo = deleteTattoo;
window.deleteReview = deleteReview;
