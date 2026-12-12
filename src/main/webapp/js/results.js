$(document).ready(function () {
    const savedScrollY = sessionStorage.getItem('resultsScrollY');
    if (savedScrollY !== null) {
        window.scrollTo(0, parseInt(savedScrollY, 10));
        sessionStorage.removeItem('resultsScrollY');
    }

    const $cardTable = $('#cardTable');
    const isServerPaginated = $cardTable.data('serverPaginated') === true;

    if (isServerPaginated) {
        $cardTable.DataTable({
            "paging": false,
            "ordering": false,
            "info": false,
            "searching": false,
            "fixedHeader": true
        });
    } else {
        $cardTable.DataTable({
            "dom": '<"top"lp>rt<"bottom"lp><"clear">',
            "fixedHeader": true,
            "initComplete": function () {
                const $bottom = $('#cardTable_wrapper .bottom');
                $bottom.css({
                    'position': 'relative',
                    'display': 'flex',
                    'align-items': 'center',
                    'justify-content': 'space-between',
                    'min-height': '46px'
                });
                const $backToTopBtn = $('<button type="button" class="btn btn-primary btn-sm">&uarr; Back to Top</button>')
                    .css({
                        'position': 'absolute',
                        'left': '50%',
                        'transform': 'translateX(-50%)'
                    })
                    .on('click', function () {
                        window.scrollTo({ top: 0, behavior: 'smooth' });
                    });
                $bottom.append($backToTopBtn);
            }
        });
    }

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