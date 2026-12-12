document.addEventListener('DOMContentLoaded', () => {
    document.querySelectorAll('input[name="searchTarget"]').forEach(radio => {
        radio.addEventListener('change', () => {
            document.getElementById('searchForm').action =
                radio.value === 'scryfall' ? 'searchScryfall' : 'searchCard';
        });
    });

    const resetBtn = document.querySelector('#searchForm button[type="reset"]');
    if (resetBtn) {
        resetBtn.addEventListener('click', resetSearchForm);
    }

    const dropdownFocusMap = {
        setCodeDropdownBtn: 'setSearchInput',
        subTypeDropdownBtn: 'subTypeSearchInput',
        legalityFormatDropdownBtn: 'formatSearchInput'
    };

    Object.entries(dropdownFocusMap).forEach(([btnId, inputId]) => {
        const btn = document.getElementById(btnId);
        if (btn) {
            btn.addEventListener('click', () => {
                setTimeout(() => document.getElementById(inputId)?.focus(), 50);
            });
        }
    });

    document.querySelectorAll('.dropdown-menu input[type="text"]').forEach(input => {
        input.addEventListener('input', () => filterDropdownOptions(input));
        input.addEventListener('keydown', e => {
            if (e.key === 'Enter') e.preventDefault();
        });
    });

    document.querySelectorAll('.type-filter-option').forEach(option => {
        option.addEventListener('click', e => {
            e.preventDefault();
            addTypeFilterChip(
                option.getAttribute('data-group'),
                option.getAttribute('data-value'),
                option.getAttribute('data-label')
            );
        });
    });

    document.querySelectorAll('[aria-labelledby="legalityStatusDropdownBtn"] a').forEach(link => {
        link.addEventListener('click', e => {
            e.preventDefault();
            selectLegalityPart('status', link.getAttribute('data-value'), link.getAttribute('data-label'));
        });
    });

    document.querySelectorAll('[aria-labelledby="legalityFormatDropdownBtn"] a').forEach(link => {
        link.addEventListener('click', e => {
            e.preventDefault();
            selectLegalityPart('format', link.getAttribute('data-value'), link.getAttribute('data-label'));
        });
    });

    // Automatically flip dropdown to dropup only when it won't fit above the viewport bottom
    $(document).on('show.bs.dropdown', '.mtg-filter-box .dropdown', function () {
        const $dropdown = $(this);
        const $menu = $dropdown.find('.dropdown-menu');
        const btnRect = this.getBoundingClientRect();

        $menu.css({ visibility: 'hidden', display: 'block' });
        const menuHeight = $menu.outerHeight();
        $menu.css({ visibility: '', display: '' });

        const topBar = document.querySelector('.mtg-sticky-bar');
        const topObstacle = topBar ? topBar.getBoundingClientRect().bottom : 0;

        const spaceBelow = window.innerHeight - btnRect.bottom;
        const spaceAbove = btnRect.top - topObstacle;

        $dropdown.toggleClass('dropup', spaceBelow < menuHeight && spaceAbove > spaceBelow);
    });
});

document.querySelectorAll('.multi-select-menu').forEach(menu => {
    menu.addEventListener('click', e => e.stopPropagation());
});

function filterDropdownOptions(inputEl) {
    const term = inputEl.value.trim().toLowerCase();
    inputEl.closest('.dropdown-menu').querySelectorAll('li.filterable-option').forEach(li => {
        li.style.display = li.textContent.trim().toLowerCase().includes(term) ? '' : 'none';
    });
}

const typeFilterState = {
    setCode: [],
    rarity: [],
    superType: [],
    cardType: [],
    subType: [],
    legalityTerm: []
};

const defaultJoinByGroup = {
    setCode: 'OR',
    rarity: 'OR',
    superType: 'AND',
    cardType: 'AND',
    subType: 'AND',
    legalityTerm: 'AND'
};

function addTypeFilterChip(group, value, displayLabel) {
    if (!value || !typeFilterState[group]) return;
    const exists = typeFilterState[group].some(item => item.value.toLowerCase() === value.toLowerCase());
    if (exists) return;

    typeFilterState[group].push({
        value: value,
        label: displayLabel || value,
        negated: false,
        join: defaultJoinByGroup[group] || 'AND'
    });
    renderTypeFilterChips(group);
}

const pendingLegalityPair = {
    statusValue: null,
    statusLabel: null,
    formatValue: null,
    formatLabel: null
};

function resetPendingLegalityPair() {
    pendingLegalityPair.statusValue = null;
    pendingLegalityPair.statusLabel = null;
    pendingLegalityPair.formatValue = null;
    pendingLegalityPair.formatLabel = null;

    const statusLabelEl = document.getElementById('legalityStatusBtnLabel');
    const formatLabelEl = document.getElementById('legalityFormatBtnLabel');
    if (statusLabelEl) statusLabelEl.textContent = '-- Select Legality --';
    if (formatLabelEl) formatLabelEl.textContent = '-- Select Format --';

    const formatSearch = document.getElementById('formatSearchInput');
    if (formatSearch) {
        formatSearch.value = '';
        filterDropdownOptions(formatSearch);
    }
}

function selectLegalityPart(partType, value, label) {
    if (!value) return;

    if (partType === 'status') {
        pendingLegalityPair.statusValue = value;
        pendingLegalityPair.statusLabel = label || value;
        document.getElementById('legalityStatusBtnLabel').textContent = pendingLegalityPair.statusLabel;
    } else if (partType === 'format') {
        pendingLegalityPair.formatValue = value;
        pendingLegalityPair.formatLabel = label || value;
        document.getElementById('legalityFormatBtnLabel').textContent = pendingLegalityPair.formatLabel;
        // Close the multi-select-menu dropdown manually since click propagation is stopped on it
        const formatDropdown = document.getElementById('legalityFormatDropdownBtn').closest('.dropdown, .dropup');
        if (formatDropdown) {
            formatDropdown.classList.remove('open');
        }
    }

    if (pendingLegalityPair.statusValue && pendingLegalityPair.formatValue) {
        const combinedValue = pendingLegalityPair.statusValue + ':' + pendingLegalityPair.formatValue;
        const combinedLabel = pendingLegalityPair.statusLabel + ' in ' + pendingLegalityPair.formatLabel;
        addTypeFilterChip('legalityTerm', combinedValue, combinedLabel);
        resetPendingLegalityPair();
    }
}

function toggleTypeNegated(group, index) {
    typeFilterState[group][index].negated = !typeFilterState[group][index].negated;
    renderTypeFilterChips(group);
}

function toggleTypeJoin(group, index) {
    const item = typeFilterState[group][index];
    item.join = (item.join === 'AND') ? 'OR' : 'AND';
    renderTypeFilterChips(group);
}

function removeTypeFilterChip(group, index) {
    typeFilterState[group].splice(index, 1);
    renderTypeFilterChips(group);
}

function createHiddenInput(name, value) {
    const input = document.createElement('input');
    input.type = 'hidden';
    input.name = name;
    input.value = value;
    return input;
}

function renderTypeFilterChips(group) {
    const container = document.getElementById(group + 'Chips');
    container.innerHTML = '';

    const items = typeFilterState[group];
    items.forEach((item, idx) => {
        const row = document.createElement('div');
        row.style.cssText = 'display:inline-flex; align-items:center; gap:6px; flex-wrap:wrap;';

        if (idx > 0) {
            const joinBtn = document.createElement('button');
            joinBtn.type = 'button';
            joinBtn.className = 'btn btn-xs ' + (item.join === 'OR' ? 'btn-warning' : 'btn-info');
            joinBtn.textContent = item.join;
            joinBtn.title = 'Click to toggle AND / OR';
            joinBtn.onclick = () => toggleTypeJoin(group, idx);
            row.appendChild(joinBtn);
        }

        const chip = document.createElement('span');
        chip.className = 'label ' + (item.negated ? 'label-danger' : 'label-primary');
        chip.style.cssText = 'display:inline-flex; align-items:center; gap:6px; padding:4px 8px; font-size:13px;';

        const negBtn = document.createElement('button');
        negBtn.type = 'button';
        negBtn.className = 'btn btn-xs btn-default';
        negBtn.style.cssText = 'padding:0 5px; font-weight:bold;';
        negBtn.textContent = item.negated ? 'NOT' : 'IS';
        negBtn.title = 'Click to toggle IS / NOT';
        negBtn.onclick = () => toggleTypeNegated(group, idx);

        const labelSpan = document.createElement('span');
        labelSpan.textContent = item.label;

        const removeBtn = document.createElement('button');
        removeBtn.type = 'button';
        removeBtn.className = 'close';
        removeBtn.style.cssText = 'float:none; color:#fff; opacity:0.85; font-size:15px;';
        removeBtn.innerHTML = '&times;';
        removeBtn.title = 'Remove';
        removeBtn.onclick = () => removeTypeFilterChip(group, idx);

        chip.append(
            negBtn,
            labelSpan,
            removeBtn,
            createHiddenInput(group, item.value),
            createHiddenInput(group + 'Negated', item.negated ? 'true' : 'false'),
            createHiddenInput(group + 'Join', idx === 0 ? 'AND' : item.join)
        );

        row.appendChild(chip);
        container.appendChild(row);
    });

    const selectedLower = new Set(items.map(i => i.value.toLowerCase()));
    document.querySelectorAll('.type-filter-option[data-group="' + group + '"]').forEach(opt => {
        const isSelected = selectedLower.has(opt.getAttribute('data-value').toLowerCase());
        opt.style.opacity = isSelected ? '0.45' : '1';
        opt.style.pointerEvents = isSelected ? 'none' : 'auto';
    });
}

function resetSearchForm() {
    setTimeout(() => {
        document.getElementById('searchForm').action = 'searchCard';

        document.querySelectorAll('.dropdown-menu input[type="text"]').forEach(input => {
            input.value = '';
            filterDropdownOptions(input);
        });

        Object.keys(typeFilterState).forEach(group => {
            typeFilterState[group] = [];
            renderTypeFilterChips(group);
        });

        resetPendingLegalityPair();
    }, 0);
}