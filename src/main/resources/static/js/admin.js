function mostrarAlertaAdmin(mensaje, tipo) {
    const wrap = document.getElementById('alertas');
    if (!wrap) return;
    wrap.innerHTML = '';
    const div = document.createElement('div');
    div.className = 'admin-alert ' + (tipo === 'error' ? 'admin-alert-error' : 'admin-alert-ok');
    div.textContent = mensaje;
    wrap.appendChild(div);
    window.scrollTo({ top: 0, behavior: 'smooth' });
}
