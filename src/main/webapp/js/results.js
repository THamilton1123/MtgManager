$(document).ready(function () {
    const savedScrollY = sessionStorage.getItem('resultsScrollY');
    if (savedScrollY !== null) {
        window.scrollTo(0, parseInt(savedScrollY, 10));
        sessionStorage.removeItem('resultsScrollY');
    }

    const $cardTable = $('#cardTable');
    $cardTable.DataTable({
        "paging": false,
        "ordering": false,
        "info": false,
        "searching": false,
        "fixedHeader": true
    });

    $('#topPageSize, #bottomPageSize').on('change', function () {
        const baseUrl = $(this).data('pagingBaseUrl');
        sessionStorage.setItem('resultsScrollY', window.scrollY);
        window.location.href = baseUrl + '&page=1&pageSize=' + $(this).val();
    });

    $('#stickyBackToTopBtn').on('click', function () {
        window.scrollTo({ top: 0, behavior: 'smooth' });
    });

    $cardTable.on('submit', 'form.card-action-box', function (e) {
        const quantity = this.quantity.value;
        const cardName = this.cardName.value;
        const isRemove = $(this).hasClass('remove-box');
        const message = isRemove
            ? 'Are you sure you want to remove ' + quantity + ' copy/copies of ' + cardName + '?'
            : 'Add ' + quantity + ' copy/copies of ' + cardName + ' to your collection?';

        if (!confirm(message)) {
            e.preventDefault();
        }
    });
});