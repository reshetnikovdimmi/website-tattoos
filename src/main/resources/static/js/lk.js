
/*------------------
     User info
--------------------*/
$('#info').click(function(e) {
    $.get('/user-info', {}, function(data) {
        $(".content-body").html(data);

    });
});
$('#profile-editing').click(function(e) {
    $.get('/profile-editing', {}, function(data) {
        $(".content-body").html(data);

    });
});
$('#user-tattoos').click(function(e) {
    $.get('/user-tattoos', {}, function(data) {
        $(".content-body").html(data);

    });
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

function loadImage(input, targetImage) {

    if (input.files && input.files[0]) {
        var reader = new FileReader();
        reader.onload = function(e) {
            targetImage.src = e.target.result;
        };
        reader.readAsDataURL(input.files[0]);
    }
}
function previewImage(input, previewElement) {
        const placeholder = document.getElementById('preview-placeholder');

        if (input.files && input.files[0]) {
            const reader = new FileReader();

            reader.onload = function(e) {
                previewElement.src = e.target.result;
                previewElement.style.display = 'block';
                if (placeholder) {
                    placeholder.style.display = 'none';
                }
            }

            reader.readAsDataURL(input.files[0]);
        }
    }

    function resetPreview() {
        const previewImage = document.getElementById('previewimage');
        const placeholder = document.getElementById('preview-placeholder');

        previewImage.src = '/img/placeholder.jpg';
        if (placeholder) {
            placeholder.style.display = 'flex';
        }

        // Очистить input file
        document.getElementById('tattoos').value = '';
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
