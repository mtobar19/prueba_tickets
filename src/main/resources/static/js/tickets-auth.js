/**
 * Utilidades compartidas de sesión y acceso HTTP autenticado.
 * Usadas por login.html, dashboard.html y los paneles de rol.
 */
const TicketsAuth = (() => {
    const CLAVE_TOKEN = "jwt_token";
    const RUTA_LOGIN = "/login";

    function obtenerToken() {
        return localStorage.getItem(CLAVE_TOKEN);
    }

    function guardarToken(token) {
        localStorage.setItem(CLAVE_TOKEN, token);
    }

    function cerrarSesion() {
        localStorage.removeItem(CLAVE_TOKEN);
        window.location.href = RUTA_LOGIN;
    }

    function irALogin() {
        window.location.href = RUTA_LOGIN;
    }

    /**
     * Envuelve fetch añadiendo el encabezado Authorization con el JWT almacenado.
     */
    function apiFetch(url, options = {}) {
        const token = obtenerToken();
        if (!token) {
            irALogin();
            return Promise.reject("Sin token");
        }
        options.headers = { ...options.headers, "Authorization": "Bearer " + token };
        return fetch(url, options);
    }

    /**
     * Envía un cuerpo JSON con el token de sesión incluido.
     */
    function apiFetchJson(url, options = {}) {
        return apiFetch(url, {
            ...options,
            headers: { ...options.headers, "Content-Type": "application/json" }
        });
    }

    return { obtenerToken, guardarToken, cerrarSesion, irALogin, apiFetch, apiFetchJson };
})();

// Expuesto de forma global porque las plantillas lo invocan desde atributos onclick.
function cerrarSesion() {
    TicketsAuth.cerrarSesion();
}
