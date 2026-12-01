/* ============================================================
   ACTIVITAR - MAIN JAVASCRIPT (ТОЧКА ВХОДА)
   ============================================================ */

'use strict';

// ============================================================
// 1. ИНИЦИАЛИЗАЦИЯ ПРИ ЗАГРУЗКЕ
// ============================================================

$(window).on('load', function() {
    // Preloader
    $(".loader").fadeOut();
    $("#preloder").delay(200).fadeOut("slow");

    // MixItUp gallery
    if ($('.gallery-filter').length > 0) {
        var containerEl = document.querySelector('.gallery-filter');
        var mixer = mixitup(containerEl);
    }

    // Masonry blog grid
    $('.blog-gird').masonry({
        itemSelector: '.grid-item',
        columnWidth: '.grid-sizer',
    });

});

// ============================================================
// 2. ИНИЦИАЛИЗАЦИЯ ПРИ READY (с защитой от отсутствия модулей)
// ============================================================

$(document).ready(function() {
    console.log('🚀 Activitar - инициализация');

    // Боковые вкладки админки (настройки, блог, отзывы, главная) загружаются через AJAX.
    // Обработчик делегированный, потому что фрагменты появляются позже main.js.
    $(document)
        .off('click.adminTabs', '.nav-pills [data-toggle="pill"]')
        .on('click.adminTabs', '.nav-pills [data-toggle="pill"]', function(e) {
            e.preventDefault();
            $(this).tab('show');
        });

    if (typeof initStickyHeader === 'function') initStickyHeader();
    if (typeof initBackgrounds === 'function') initBackgrounds();
    if (typeof initMobileMenu === 'function') initMobileMenu();
    if (typeof initOwlCarousels === 'function') initOwlCarousels();
    if (typeof initMagnificPopup === 'function') initMagnificPopup();
    if (typeof initNiceSelect === 'function') initNiceSelect();
    if (typeof initTimetableFilter === 'function') initTimetableFilter();
    if (typeof initVideoCarousel === 'function') initVideoCarousel();
});
