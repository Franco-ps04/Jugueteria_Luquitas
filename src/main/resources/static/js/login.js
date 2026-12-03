(() => {
    const form = document.getElementById('form-login');
    const errorBox = document.getElementById('login-api-error');
    if (!form || !errorBox) return;

    form.addEventListener('submit', async (event) => {
        if (form.dataset.jwtReady === 'true') return;
        event.preventDefault();
        errorBox.classList.add('d-none');
        const button = form.querySelector('button[type="submit"]');
        const originalText = button.textContent;
        button.disabled = true;
        button.textContent = 'Verificando...';
        try {
            const response = await fetch('/api/auth/login', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    correo: document.getElementById('correo').value.trim(),
                    contrasena: document.getElementById('contrasena').value
                })
            });
            if (!response.ok) {
                let mensaje = 'Correo o contraseña incorrectos.';
                try { const data = await response.json(); mensaje = data.message || data.error || mensaje; }
                catch (_) { try { mensaje = (await response.text()) || mensaje; } catch (_) { /* usa mensaje base */ } }
                errorBox.textContent = mensaje;
                errorBox.classList.remove('d-none');
                button.disabled = false;
                button.textContent = originalText;
                return;
            }
            const data = await response.json();
            if (!data.token) throw new Error('La API no devolvió el token JWT.');
            localStorage.setItem('jwtToken', data.token);
            localStorage.setItem('jwtRole', data.rol || '');
            // Se conserva la sesión de formulario para las páginas Thymeleaf;
            // la API REST usa el JWT almacenado en el navegador.
            form.dataset.jwtReady = 'true';
            form.submit();
        } catch (error) {
            errorBox.textContent = error.message || 'No fue posible conectar con el servidor.';
            errorBox.classList.remove('d-none');
            button.disabled = false;
            button.textContent = originalText;
        }
    });
})();
