"use strict";

document.querySelectorAll("[data-toggle-password]").forEach((button) => {
    const password = document.getElementById(button.getAttribute("aria-controls"));

    if (!password) {
        return;
    }

    button.addEventListener("click", () => {
        const showPassword = password.type === "password";
        password.type = showPassword ? "text" : "password";
        button.textContent = showPassword ? "Hide" : "Show";
        button.setAttribute("aria-label", showPassword ? "Hide password" : "Show password");
        button.setAttribute("aria-pressed", String(showPassword));
    });
});
