// Board editor of the composition form (admin).
//
// The whole state is one array, `units`. Every change goes through a small function that edits the array and
// calls render(), which redraws the board, the build summary and the hidden form fields from scratch. Saving is
// an ordinary form POST of those fields; the server checks every rule again (1-10 units, one unit per hex,
// at most 3 items, exactly one picture), so this script only makes editing comfortable.
(function () {
    'use strict';

    var editor = document.querySelector('[data-composition-editor]');
    if (!editor) {
        return;
    }

    var MAX_UNITS = 10;
    var MAX_ITEMS = 3;
    var ROWS = 4;
    var COLUMNS = 7;

    var board = editor.querySelector('[data-board]');
    var summary = editor.querySelector('[data-build-summary]');
    var fields = editor.querySelector('[data-unit-fields]');
    var message = editor.querySelector('[data-editor-message]');
    var unitCount = editor.querySelector('[data-unit-count]');

    // Game data from the palette tiles, looked up by id.
    var champions = {};
    editor.querySelectorAll('[data-champion-id]').forEach(function (tile) {
        if (tile.dataset.name) {
            champions[tile.dataset.championId] = tile.dataset;
        }
    });
    var items = {};
    editor.querySelectorAll('[data-item-id]').forEach(function (tile) {
        items[tile.dataset.itemId] = tile.dataset;
    });

    // { championId, row, column, stars, carry, cover, items: [itemId, ...] }
    var units = [];
    var selected = null; // index of the unit that clicked items go to

    editor.querySelectorAll('[data-initial-units] li').forEach(function (li) {
        units.push({
            championId: li.dataset.championId,
            row: parseInt(li.dataset.row, 10),
            column: parseInt(li.dataset.column, 10),
            stars: parseInt(li.dataset.stars, 10) || 2,
            carry: li.dataset.carry === 'true',
            cover: li.dataset.cover === 'true',
            items: li.dataset.items ? li.dataset.items.split(',') : []
        });
    });

    // ---- changes of the state ----

    function unitAt(row, column) {
        for (var i = 0; i < units.length; i++) {
            if (units[i].row === row && units[i].column === column) {
                return i;
            }
        }
        return -1;
    }

    function placeChampion(championId, row, column) {
        var existing = unitAt(row, column);
        if (existing !== -1) {
            // dropping on an occupied hex replaces that champion; its items stay, they belong to the hex's role
            units[existing].championId = championId;
            selected = existing;
        } else if (units.length >= MAX_UNITS) {
            return showMessage('A composition has at most ' + MAX_UNITS + ' units.');
        } else {
            units.push({championId: championId, row: row, column: column, stars: 2, carry: false, cover: false, items: []});
            selected = units.length - 1;
        }
        render();
    }

    /** Back line first, from the left: where a clicked champion goes. */
    function firstFreeHex() {
        for (var row = ROWS - 1; row >= 0; row--) {
            for (var column = 0; column < COLUMNS; column++) {
                if (unitAt(row, column) === -1) {
                    return {row: row, column: column};
                }
            }
        }
        return null;
    }

    function moveUnit(index, row, column) {
        var other = unitAt(row, column);
        if (other !== -1) {
            // swap places
            units[other].row = units[index].row;
            units[other].column = units[index].column;
        }
        units[index].row = row;
        units[index].column = column;
        selected = index;
        render();
    }

    function removeUnit(index) {
        units.splice(index, 1);
        selected = null;
        render();
    }

    function giveItem(index, itemId) {
        if (index === null || !units[index]) {
            return showMessage('Select a unit first: click it on the board or in the list.');
        }
        if (units[index].items.length >= MAX_ITEMS) {
            return showMessage(champions[units[index].championId].name + ' already holds ' + MAX_ITEMS + ' items.');
        }
        units[index].items.push(itemId);
        selected = index;
        render();
    }

    // ---- drawing ----

    function render() {
        hideMessage();
        // exactly one unit is the picture of the composition; keep one chosen when units come and go
        if (units.length > 0 && !units.some(function (unit) { return unit.cover; })) {
            units[0].cover = true;
        }
        renderBoard();
        renderSummary();
        renderFields();
        unitCount.textContent = units.length + ' / ' + MAX_UNITS + ' units';
    }

    function renderBoard() {
        board.querySelectorAll('[data-row]').forEach(function (hex) {
            var index = unitAt(parseInt(hex.dataset.row, 10), parseInt(hex.dataset.column, 10));
            hex.innerHTML = '';
            hex.className = 'hex hex--drop';
            hex.removeAttribute('draggable');
            hex.removeAttribute('title');
            delete hex.dataset.unitIndex;
            if (index === -1) {
                return;
            }
            var unit = units[index];
            var champion = champions[unit.championId] || {name: '?', cost: 1};
            hex.className = 'hex hex--drop hex--unit hex--cost-' + champion.cost + (index === selected ? ' is-selected' : '');
            hex.draggable = true;
            hex.title = champion.name;
            hex.dataset.unitIndex = index;
            var inner = element('div', 'hex__inner');
            inner.appendChild(element('span', 'hex__fallback', champion.name.charAt(0)));
            if (champion.icon) {
                inner.appendChild(icon(champion.icon, champion.name));
            }
            hex.appendChild(inner);
            hex.appendChild(element('span', 'hex__stars', '★'.repeat(unit.stars)));
            if (unit.items.length > 0) {
                var itemsBox = element('span', 'hex__items');
                unit.items.forEach(function (itemId) {
                    var item = items[itemId] || {name: '?'};
                    var slot = element('span', 'hex__item');
                    if (item.icon) {
                        slot.appendChild(icon(item.icon, item.name));
                    }
                    itemsBox.appendChild(slot);
                });
                hex.appendChild(itemsBox);
            }
        });
    }

    function renderSummary() {
        summary.innerHTML = '';
        if (units.length === 0) {
            summary.appendChild(element('li', 'build-summary__empty muted', 'No units yet. Drag a champion onto the board.'));
            return;
        }
        units.forEach(function (unit, index) {
            var champion = champions[unit.championId] || {name: '?', cost: 1};
            var li = element('li', 'build-summary__unit stat-icon--cost-' + champion.cost + (index === selected ? ' is-selected' : ''));
            li.dataset.unitIndex = index;

            var portrait = element('span', 'stat-icon stat-icon--cost-' + champion.cost);
            portrait.appendChild(element('span', 'stat-icon__fallback', champion.name.charAt(0)));
            if (champion.icon) {
                portrait.appendChild(icon(champion.icon, champion.name));
            }
            li.appendChild(portrait);
            li.appendChild(element('span', 'build-summary__name', champion.name));

            var stars = document.createElement('select');
            stars.setAttribute('aria-label', 'Stars of ' + champion.name);
            [1, 2, 3].forEach(function (count) {
                var option = element('option', null, count + '★');
                option.value = count;
                option.selected = unit.stars === count;
                stars.appendChild(option);
            });
            stars.addEventListener('change', function () {
                unit.stars = parseInt(stars.value, 10);
                render();
            });
            li.appendChild(stars);

            li.appendChild(checkbox('Carry', unit.carry, 'checkbox', function (checked) {
                unit.carry = checked;
                render();
            }));
            li.appendChild(checkbox('Picture', unit.cover, 'radio', function () {
                units.forEach(function (other) { other.cover = false; });
                unit.cover = true;
                render();
            }));

            var itemsBox = element('span', 'build-summary__items');
            unit.items.forEach(function (itemId, slot) {
                var item = items[itemId] || {name: '?'};
                var button = element('button', 'build-summary__item');
                button.type = 'button';
                button.title = 'Remove ' + item.name;
                if (item.icon) {
                    button.appendChild(icon(item.icon, item.name));
                } else {
                    button.textContent = item.name;
                }
                button.addEventListener('click', function () {
                    unit.items.splice(slot, 1);
                    render();
                });
                itemsBox.appendChild(button);
            });
            for (var empty = unit.items.length; empty < MAX_ITEMS; empty++) {
                itemsBox.appendChild(element('span', 'build-summary__slot'));
            }
            li.appendChild(itemsBox);

            var remove = element('button', 'link-button link-button--danger', 'Remove');
            remove.type = 'button';
            remove.addEventListener('click', function () {
                removeUnit(index);
            });
            li.appendChild(remove);

            li.addEventListener('click', function (event) {
                if (event.target.closest('button, select, input, label')) {
                    return;
                }
                selected = index;
                render();
            });
            summary.appendChild(li);
        });
    }

    /** The hidden fields the server binds to CompositionForm.units. */
    function renderFields() {
        fields.innerHTML = '';
        units.forEach(function (unit, index) {
            var prefix = 'units[' + index + '].';
            hidden(prefix + 'championId', unit.championId);
            hidden(prefix + 'boardRow', unit.row);
            hidden(prefix + 'boardColumn', unit.column);
            hidden(prefix + 'starLevel', unit.stars);
            hidden(prefix + 'carry', unit.carry);
            hidden(prefix + 'cover', unit.cover);
            unit.items.forEach(function (itemId, slot) {
                hidden(prefix + 'itemIds[' + slot + ']', itemId);
            });
        });
    }

    // ---- drag and drop ----

    // What is being dragged travels as text: "champion:12", "item:40" or "unit:3" (index in `units`).
    editor.addEventListener('dragstart', function (event) {
        var source = event.target.closest('[data-champion-id], [data-item-id], [data-unit-index]');
        if (!source) {
            return;
        }
        var data = source.dataset.unitIndex !== undefined && source.classList.contains('hex')
            ? 'unit:' + source.dataset.unitIndex
            : source.dataset.championId ? 'champion:' + source.dataset.championId : 'item:' + source.dataset.itemId;
        event.dataTransfer.setData('text/plain', data);
        event.dataTransfer.effectAllowed = 'move';
    });

    board.addEventListener('dragover', function (event) {
        var hex = event.target.closest('[data-row]');
        if (hex) {
            event.preventDefault(); // allows dropping here
            hex.classList.add('is-drop-target');
        }
    });

    board.addEventListener('dragleave', function (event) {
        var hex = event.target.closest('[data-row]');
        if (hex) {
            hex.classList.remove('is-drop-target');
        }
    });

    board.addEventListener('drop', function (event) {
        var hex = event.target.closest('[data-row]');
        if (!hex) {
            return;
        }
        event.preventDefault();
        board.querySelectorAll('.is-drop-target').forEach(function (target) {
            target.classList.remove('is-drop-target');
        });
        var row = parseInt(hex.dataset.row, 10);
        var column = parseInt(hex.dataset.column, 10);
        var parts = event.dataTransfer.getData('text/plain').split(':');
        if (parts[0] === 'champion') {
            placeChampion(parts[1], row, column);
        } else if (parts[0] === 'unit') {
            moveUnit(parseInt(parts[1], 10), row, column);
        } else if (parts[0] === 'item') {
            var index = unitAt(row, column);
            if (index === -1) {
                render();
                return showMessage('Drop items on a champion.');
            }
            giveItem(index, parts[1]);
        }
    });

    // Items can also be dropped on a unit in the build summary.
    summary.addEventListener('dragover', function (event) {
        if (event.target.closest('[data-unit-index]')) {
            event.preventDefault();
        }
    });
    summary.addEventListener('drop', function (event) {
        var li = event.target.closest('[data-unit-index]');
        var parts = event.dataTransfer.getData('text/plain').split(':');
        if (li && parts[0] === 'item') {
            event.preventDefault();
            giveItem(parseInt(li.dataset.unitIndex, 10), parts[1]);
        }
    });

    // A unit dragged off the board (and dropped anywhere else in the editor) is removed.
    editor.addEventListener('dragover', function (event) {
        if (!event.target.closest('[data-board], [data-build-summary]')) {
            event.preventDefault();
        }
    });
    editor.addEventListener('drop', function (event) {
        if (event.target.closest('[data-board], [data-build-summary]')) {
            return;
        }
        var parts = event.dataTransfer.getData('text/plain').split(':');
        if (parts[0] === 'unit') {
            event.preventDefault();
            removeUnit(parseInt(parts[1], 10));
        }
    });

    // ---- clicking instead of dragging ----

    editor.addEventListener('click', function (event) {
        var tile = event.target.closest('.palette__tile');
        if (tile && tile.dataset.championId) {
            var hex = firstFreeHex();
            if (!hex) {
                return showMessage('The board is full.');
            }
            placeChampion(tile.dataset.championId, hex.row, hex.column);
        } else if (tile && tile.dataset.itemId) {
            giveItem(selected, tile.dataset.itemId);
        } else {
            var unitHex = event.target.closest('.hex[data-unit-index]');
            if (unitHex) {
                selected = parseInt(unitHex.dataset.unitIndex, 10);
                render();
            }
        }
    });

    // ---- palette tabs and search ----

    var tabs = editor.querySelectorAll('[data-palette-tab]');
    tabs.forEach(function (tab) {
        tab.addEventListener('click', function () {
            tabs.forEach(function (other) {
                var active = other === tab;
                other.classList.toggle('is-active', active);
                other.setAttribute('aria-selected', String(active));
                editor.querySelector('[data-palette-panel="' + other.dataset.paletteTab + '"]').hidden = !active;
            });
        });
    });

    var search = editor.querySelector('[data-palette-search]');
    search.addEventListener('input', function () {
        var text = search.value.trim().toLowerCase();
        editor.querySelectorAll('.palette__tile').forEach(function (tile) {
            tile.hidden = tile.dataset.name.toLowerCase().indexOf(text) === -1;
        });
    });
    search.addEventListener('keydown', function (event) {
        if (event.key === 'Enter') {
            event.preventDefault(); // Enter must not submit the composition form
        }
    });

    // ---- small helpers ----

    function element(tag, className, text) {
        var node = document.createElement(tag);
        if (className) {
            node.className = className;
        }
        if (text !== undefined) {
            node.textContent = text;
        }
        return node;
    }

    function icon(src, alt) {
        var img = document.createElement('img');
        img.src = src;
        img.alt = alt;
        img.draggable = false;
        img.onerror = function () { img.remove(); };
        return img;
    }

    function checkbox(label, checked, type, onChange) {
        var wrapper = element('label', 'build-summary__toggle');
        var input = document.createElement('input');
        input.type = type;
        if (type === 'radio') {
            input.name = 'editor-cover';
        }
        input.checked = checked;
        input.addEventListener('change', function () {
            onChange(input.checked);
        });
        wrapper.appendChild(input);
        wrapper.appendChild(document.createTextNode(' ' + label));
        return wrapper;
    }

    function hidden(name, value) {
        var input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        fields.appendChild(input);
    }

    function showMessage(text) {
        message.textContent = text;
        message.hidden = false;
    }

    function hideMessage() {
        message.hidden = true;
    }

    render();
})();
