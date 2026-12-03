// Limpia el token de la API al cerrar la sesión HTML.
document.addEventListener('submit', (event) => {
    if (event.target.matches('.nav-logout-form')) {
        try { localStorage.removeItem('jwtToken'); } catch (_) { /* almacenamiento deshabilitado */ }
    }
});
