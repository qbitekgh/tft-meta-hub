// Drag and drop of compositions on the tier list page of the admin panel.
// A drop only fills the hidden move form (composition, tier, position) and sends it; the server changes the order
// (TierList.moveComposition) and the page reloads, so there is no second copy of the order in JavaScript.
(function () {
    'use strict';

    var board = document.querySelector('[data-tier-board="true"]');
    var form = document.querySelector('[data-move-form]');
    if (!board || !form) {
        return;
    }

    var dragged = null;

    board.addEventListener('dragstart', function (event) {
        var item = event.target.closest('[data-composition-id]');
        if (!item) {
            return;
        }
        dragged = item;
        item.classList.add('is-dragging');
        event.dataTransfer.effectAllowed = 'move';
        event.dataTransfer.setData('text/plain', item.dataset.compositionId);
    });

    board.addEventListener('dragend', function () {
        if (dragged) {
            dragged.classList.remove('is-dragging');
        }
        clearMarkers();
    });

    board.addEventListener('dragover', function (event) {
        var zone = event.target.closest('[data-drop-zone]');
        if (!zone || !dragged) {
            return;
        }
        event.preventDefault(); // allows dropping here
        clearMarkers();
        var before = itemAfterPointer(zone, event.clientX);
        if (before) {
            before.classList.add('is-drop-before');
        } else {
            zone.classList.add('is-drop-end');
        }
    });

    board.addEventListener('drop', function (event) {
        var zone = event.target.closest('[data-drop-zone]');
        if (!zone || !dragged) {
            return;
        }
        event.preventDefault();
        var before = itemAfterPointer(zone, event.clientX);
        // Position among the compositions of the target tier, counted without the dragged one (1 = first).
        var others = Array.prototype.filter.call(zone.querySelectorAll('[data-composition-id]'), function (item) {
            return item !== dragged;
        });
        var position = before ? others.indexOf(before) + 1 : others.length + 1;

        form.elements.compositionId.value = dragged.dataset.compositionId;
        form.elements.tier.value = zone.closest('[data-tier]').dataset.tier;
        form.elements.position.value = position;
        form.submit();
    });

    /** The first composition of the row whose middle is right of the pointer: the dragged one goes before it. */
    function itemAfterPointer(zone, x) {
        var items = zone.querySelectorAll('[data-composition-id]');
        for (var i = 0; i < items.length; i++) {
            if (items[i] === dragged) {
                continue;
            }
            var box = items[i].getBoundingClientRect();
            if (x < box.left + box.width / 2) {
                return items[i];
            }
        }
        return null;
    }

    function clearMarkers() {
        board.querySelectorAll('.is-drop-before, .is-drop-end').forEach(function (element) {
            element.classList.remove('is-drop-before', 'is-drop-end');
        });
    }
})();
