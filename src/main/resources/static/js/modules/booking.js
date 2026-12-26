(function () {
    'use strict';
    var service = document.getElementById('serviceItemId');
    var date = document.getElementById('date');
    var time = document.getElementById('startTime');
    var status = document.getElementById('booking-slots-status');
    if (!service || !date || !time) return;

    function setStatus(text) {
        if (status) status.textContent = text || '';
    }

    function loadSlots() {
        time.innerHTML = '';
        var placeholder = document.createElement('option');
        placeholder.value = '';
        placeholder.textContent = 'Выберите время';
        time.appendChild(placeholder);
        if (!service.value || !date.value) {
            setStatus('Сначала выберите услугу и дату');
            return;
        }
        setStatus('Загружаем свободное время...');
        fetch('/booking/slots?date=' + encodeURIComponent(date.value) + '&serviceId=' + encodeURIComponent(service.value), {
            headers: { 'Accept': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
            credentials: 'same-origin'
        }).then(function (response) {
            if (!response.ok) throw new Error('HTTP ' + response.status);
            return response.json();
        }).then(function (slots) {
            time.innerHTML = '';
            if (!Array.isArray(slots) || !slots.length) {
                var empty = document.createElement('option');
                empty.value = '';
                empty.textContent = 'Нет свободного времени';
                time.appendChild(empty);
                setStatus('На выбранную дату свободных слотов нет');
                return;
            }
            slots.forEach(function (slot) {
                var option = document.createElement('option');
                option.value = String(slot.start).substring(11, 16);
                option.textContent = String(slot.start).substring(11, 16) + ' — ' + String(slot.end).substring(11, 16);
                time.appendChild(option);
            });
            setStatus('Выберите удобное время');
        }).catch(function () {
            setStatus('Не удалось загрузить свободное время');
        });
    }
    service.addEventListener('change', loadSlots);
    date.addEventListener('change', loadSlots);
    if (service.value && date.value) loadSlots();
})();
