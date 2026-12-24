/* ============================================================
   ACTIONS MODULE — delegated data-action handlers
   Replaces inline onclick attributes in templates.
   ============================================================ */
(function(window) {
    'use strict';

    function actionArgs(el) {
        var args = [];
        if (el.dataset.thisFirst === 'true') {
            args.push(el);
        }
        if (el.dataset.arg !== undefined) {
            args.push(el.dataset.arg);
        }
        if (el.dataset.argDataset) {
            args.push(el.dataset[el.dataset.argDataset]);
        }
        if (el.dataset.passThis === 'true') {
            args.push(el);
        }
        return args;
    }

    document.addEventListener('click', function(event) {
        var el = event.target.closest('[data-action]');
        if (!el) return;

        var name = el.dataset.action;
        if (name === 'admin-fragment') {
            event.preventDefault();
            if (typeof window.updateAdminFragment === 'function') {
                window.updateAdminFragment(el.getAttribute('href'));
            }
            return;
        }
        if (name === 'triggerClick') {
            var target = document.getElementById(el.dataset.arg);
            // Клик по самому input (в том числе программный) не должен
            // повторно всплывать на обёртку и запускать target.click() заново.
            if (event.target === target) return;
            event.preventDefault();
            if (target) target.click();
            return;
        }

        var fn = window[name];
        if (typeof fn !== 'function') return;
        event.preventDefault();
        fn.apply(el, actionArgs(el));
    });
})(window);
