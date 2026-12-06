(() => {
    const canvas = document.querySelector('#board');
    const context = canvas.getContext('2d');
    const field = document.querySelector('#typing');
    const status = document.querySelector('#status');
    const welcome = document.querySelector('#welcome');
    const preferences = document.querySelector('#preferences');
    const settingsButton = document.querySelector('#settings-button');
    const homeButton = document.querySelector('#home-button');
    const start = document.querySelector('#start');
    const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
    const storageKey = 'lettere-tv-settings';
    const fullscreenRoot = document.documentElement;
    let screen = 'home';
    let exerciseFullscreen = false;
    let frame = 0;
    let timer = 0;

    function saved(key) {
        try {
            return localStorage.getItem(key) ?? '';
        } catch {
            return '';
        }
    }

    function save() {
        try {
            localStorage.setItem(storageKey, storedSettings());
        } catch {
            // Changes can still be used during this session.
        }
    }

    function rgb(value) {
        return '#' + value.toString(16).padStart(6, '0');
    }

    function requestDraw() {
        clearTimeout(timer);
        if (!frame && screen === 'exercise') {
            frame = requestAnimationFrame(render);
        }
    }

    function render(now) {
        frame = 0;
        const width = canvas.clientWidth;
        const height = canvas.clientHeight;
        const ratio = window.devicePixelRatio || 1;
        const pixelWidth = Math.round(width * ratio);
        const pixelHeight = Math.round(height * ratio);
        if (canvas.width !== pixelWidth || canvas.height !== pixelHeight) {
            canvas.width = pixelWidth;
            canvas.height = pixelHeight;
        }
        context.setTransform(ratio, 0, 0, ratio, 0, 0);
        context.fillStyle = rgb(boardBackground());
        context.fillRect(0, 0, width, height);
        context.fillStyle = rgb(boardForeground());
        const delay = drawBoard(width, height, now);
        const displayed = boardText();
        if (status.textContent !== displayed) {
            status.textContent = displayed;
        }
        if (delay === 0) {
            requestDraw();
        } else if (delay > 0) {
            timer = setTimeout(requestDraw, delay);
        }
    }

    function show(next) {
        screen = next;
        welcome.hidden = next !== 'home';
        preferences.hidden = next !== 'settings';
        canvas.hidden = next !== 'exercise';
        if (next === 'exercise') {
            if (document.fullscreenEnabled && !document.fullscreenElement) {
                fullscreenRoot.requestFullscreen().catch(() => {
                    // The exercise also works in a regular browser window.
                });
            }
            start.textContent = 'Riprendi';
            canvas.classList.toggle('hide-pointer', hideBoardPointer());
            field.focus({ preventScroll: true });
            requestDraw();
        } else {
            exitExerciseFullscreen();
            cancelAnimationFrame(frame);
            frame = 0;
            clearTimeout(timer);
            settleBoard();
            field.value = '';
            if (next === 'settings') {
                buildSettings();
                preferences.scrollTop = 0;
                homeButton.focus();
            } else {
                const { bindings, keys } = JSON.parse(settingsInfo());
                const shortcuts = new Map(bindings.map(([id, , key]) => [id, key]));
                const labels = new Map(keys);
                document.querySelector('#mode-key').textContent = labels.get(shortcuts.get('TOGGLE_MODE'));
                document.querySelector('#clear-key').textContent = labels.get(shortcuts.get('CLEAR'));
                start.focus();
            }
        }
    }

    function exitExerciseFullscreen() {
        if (document.fullscreenElement === fullscreenRoot) {
            exerciseFullscreen = false;
            document.exitFullscreen().catch(() => {});
        }
    }

    function buildSettings() {
        const { sections, bindings, keys } = JSON.parse(settingsInfo());
        const fields = document.querySelector('#setting-fields');
        fields.replaceChildren();
        for (const [title, ...options] of sections) {
            const group = document.createElement('fieldset');
            const legend = document.createElement('legend');
            legend.textContent = title;
            group.append(legend);
            for (const [id, label, kind, value, min, max, step, unit] of options) {
                const row = document.createElement('label');
                row.className = 'setting';
                const caption = document.createElement('span');
                caption.textContent = label;
                const control = document.createElement('input');
                const right = document.createElement('span');
                right.className = 'setting-value';
                right.append(control);
                const readout = document.createElement('output');
                if (kind === 'TOGGLE') {
                    control.type = 'checkbox';
                    control.checked = value !== 0;
                } else if (kind === 'COLOR') {
                    control.type = 'color';
                    control.value = rgb(value);
                    readout.textContent = control.value.toUpperCase();
                    right.append(readout);
                } else {
                    control.type = 'range';
                    control.min = min;
                    control.max = max;
                    control.step = step;
                    control.value = value;
                    readout.textContent = value + unit;
                    right.append(readout);
                }
                control.addEventListener('input', () => {
                    let chosen;
                    if (kind === 'TOGGLE') {
                        chosen = Number(control.checked);
                    } else if (kind === 'COLOR') {
                        chosen = parseInt(control.value.slice(1), 16);
                        readout.textContent = control.value.toUpperCase();
                    } else {
                        chosen = Number(control.value);
                        readout.textContent = chosen + unit;
                    }
                    changeSetting(id, chosen);
                    save();
                });
                row.append(caption, right);
                group.append(row);
            }
            fields.append(group);
        }

        const group = document.createElement('fieldset');
        const legend = document.createElement('legend');
        legend.textContent = 'Scorciatoie';
        group.append(legend);
        const controls = new Map();
        for (const [id, label, selected] of bindings) {
            const row = document.createElement('label');
            row.className = 'setting';
            const select = document.createElement('select');
            for (const [key, name] of keys) {
                select.add(new window.Option(name, key, key === selected, key === selected));
            }
            controls.set(id, select);
            select.addEventListener('change', () => {
                changeBinding(id, select.value);
                save();
                for (const [binding, , key] of JSON.parse(settingsInfo()).bindings) {
                    controls.get(binding).value = key;
                }
            });
            row.append(label, select);
            group.append(row);
        }
        fields.append(group);
    }

    function type(text, repeat = false, animate = true) {
        if (!typeBoardText(text, repeat, animate && !reducedMotion.matches, performance.now())) {
            return false;
        }
        if (screen === 'home') {
            show('exercise');
        } else {
            requestDraw();
        }
        return true;
    }

    function consumeInput(animate = true) {
        if (screen === 'exercise' && field.value) {
            const text = field.value;
            field.value = '';
            type(text, false, animate);
        }
    }

    const previous = saved('lettere-tv-brightness');
    startBoard(/^\d+$/.test(previous) ? Number(previous) : -1, saved(storageKey), context);
    document.addEventListener('fullscreenchange', () => {
        const active = document.fullscreenElement === fullscreenRoot;
        const exited = exerciseFullscreen && !active;
        exerciseFullscreen = active;
        if (active && screen !== 'exercise') {
            exitExerciseFullscreen();
        } else if (exited && screen === 'exercise') {
            show('home');
        }
    });
    window.addEventListener('keydown', (event) => {
        if (event.defaultPrevented || event.isComposing || event.ctrlKey || event.metaKey ||
            (event.altKey && !event.getModifierState('AltGraph'))) {
            return;
        }
        if (event.key === 'Escape') {
            event.preventDefault();
            if (!event.repeat && screen !== 'home') show('home');
            return;
        }
        if (screen === 'settings') return;
        if (screen === 'home' && event.target instanceof HTMLButtonElement &&
            (event.key === 'Enter' || event.key === ' ')) {
            return;
        }
        const brightness = boardBrightness();
        if (screen === 'exercise' && pressBoardKey(event.key, event.repeat)) {
            event.preventDefault();
            if (brightness !== boardBrightness()) save();
            if (!event.repeat) requestDraw();
        } else if ([...event.key].length === 1 &&
            ((event.repeat && !repeatBoardCharacters()) || document.activeElement !== field)) {
            if (type(event.key, event.repeat)) event.preventDefault();
        }
    });
    field.addEventListener('input', (event) => {
        if (!event.isComposing) consumeInput(event.inputType !== 'insertFromPaste');
    });
    field.addEventListener('compositionend', () => setTimeout(consumeInput, 0));
    start.addEventListener('click', () => show('exercise'));
    settingsButton.addEventListener('click', () => show('settings'));
    homeButton.addEventListener('click', () => show('home'));
    document.querySelector('#reset-settings').addEventListener('click', () => {
        if (window.confirm('Ripristinare tutte le impostazioni?')) {
            resetSettings();
            save();
            buildSettings();
        }
    });
    canvas.addEventListener('click', () => field.focus({ preventScroll: true }));
    window.addEventListener('resize', requestDraw);
    show('home');
})();
