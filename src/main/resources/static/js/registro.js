(() => {
    const form = document.getElementById('form-registro');
    const tipo = document.getElementById('tipoDocumento');
    const numero = document.getElementById('dniRuc');
    const etiqueta = document.getElementById('etiqueta-documento');
    const ayuda = document.getElementById('ayuda-documento');
    if (!form || !tipo || !numero) return;

    const configuracion = {
        DNI: {
            label: 'Número de DNI', placeholder: '12345678', max: 8, pattern: '[0-9]{8}',
            help: 'DNI: exactamente 8 dígitos, sin puntos ni espacios.', invalid: 'El DNI debe tener exactamente 8 dígitos.'
        },
        RUC10: {
            label: 'Número de RUC 10', placeholder: '10XXXXXXXXX', max: 11, pattern: '10[0-9]{9}',
            help: '11 dígitos: comienza con 10, seguido de 8 dígitos del DNI y el dígito verificador.', invalid: 'El RUC 10 debe tener 11 dígitos y comenzar con 10.'
        },
        RUC20: {
            label: 'Número de RUC 20', placeholder: '20XXXXXXXXX', max: 11, pattern: '20[0-9]{9}',
            help: '11 dígitos: comienza con 20 y termina con el dígito verificador.', invalid: 'El RUC 20 debe tener 11 dígitos y comenzar con 20.'
        },
        CE: {
            label: 'Número de carnet de extranjería', placeholder: '123456789', max: 9, pattern: '[0-9]{9}',
            help: 'Ingresa los 9 dígitos del carnet de extranjería.', invalid: 'El carnet de extranjería debe tener 9 dígitos.'
        }
    };

    function actualizarDocumento(limpiar = false) {
        const cfg = configuracion[tipo.value];
        if (!cfg) {
            etiqueta.textContent = 'Número de documento';
            numero.placeholder = 'Selecciona primero un tipo';
            numero.maxLength = 11;
            numero.removeAttribute('pattern');
            ayuda.textContent = 'Selecciona el tipo de documento para ver el formato esperado.';
            return;
        }
        etiqueta.textContent = cfg.label;
        numero.placeholder = cfg.placeholder;
        numero.maxLength = cfg.max;
        numero.pattern = cfg.pattern;
        numero.inputMode = 'numeric';
        ayuda.textContent = cfg.help;
        if (limpiar) numero.value = '';
        numero.setCustomValidity('');
    }

    tipo.addEventListener('change', () => actualizarDocumento(true));
    numero.addEventListener('input', () => {
        numero.value = numero.value.replace(/\D/g, '').slice(0, Number(numero.maxLength || 11));
        numero.setCustomValidity('');
    });

    form.addEventListener('submit', (event) => {
        actualizarDocumento(false);
        const cfg = configuracion[tipo.value];
        if (!cfg) {
            tipo.setCustomValidity('Selecciona un tipo de documento.');
            tipo.reportValidity();
            event.preventDefault();
            return;
        }
        tipo.setCustomValidity('');
        const regex = new RegExp('^(?:' + cfg.pattern + ')$');
        if (!regex.test(numero.value)) {
            numero.setCustomValidity(cfg.invalid);
            numero.reportValidity();
            event.preventDefault();
            return;
        }
        numero.setCustomValidity('');
        if (!form.checkValidity()) {
            event.preventDefault();
            form.reportValidity();
        }
    });

    actualizarDocumento(false);
})();
