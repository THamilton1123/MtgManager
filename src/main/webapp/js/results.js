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
        const dt = $cardTable.DataTable({
            "dom": '<"top"lp>rt<"bottom"lp><"clear">',
            "fixedHeader": true,
            "order": [[2, "asc"]],
            "columnDefs": [
                { "orderable": false, "targets": [0, 5] }
            ],
            "initComplete": function () {
                const $wrapper = $('#cardTable_wrapper');
                const $bottom = $wrapper.find('.bottom');
                $bottom.addClass('mtg-sticky-bottom-bar mtg-pagination-bar');
                $bottom.find('.dataTables_length, .dataTables_paginate').css('margin', '0');

                const $backToTopBtn = $('<button type="button" class="btn btn-primary btn-sm">&uarr; Back to Top</button>')
                    .on('click', function () {
                        window.scrollTo({ top: 0, behavior: 'smooth' });
                    });

                $bottom.find('.dataTables_paginate').before($backToTopBtn);
                $wrapper.closest('.table-responsive').after($bottom);

                // Add (Page X of Y) indicator to both top and bottom length controls
                $('.dataTables_length label').append('<span class="mtg-page-indicator" style="margin-left: 4px;"></span>');
            }
        });

        function updatePageIndicator() {
            const info = dt.page.info();
            const currentPage = info.pages > 0 ? info.page + 1 : 1;
            const totalPages = Math.max(1, info.pages);
            $('.mtg-page-indicator').text('(Page ' + currentPage + ' of ' + totalPages + ')');
        }

        updatePageIndicator();
        dt.on('draw', updatePageIndicator);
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