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

document.querySelectorAll("[data-demo-login]").forEach((form) => {
    form.addEventListener("submit", (event) => {
        event.preventDefault();
        const destination = form.getAttribute("data-success-url");

        if (destination) {
            window.location.assign(destination);
            return;
        }

        const feedback = form.querySelector("[data-login-feedback]");

        if (feedback) {
            feedback.textContent = "This is a demo login page. No credentials are checked or sent.";
        }
    });
});

document.querySelectorAll("[data-demo-link]").forEach((link) => {
    link.addEventListener("click", (event) => {
        event.preventDefault();
        const feedback = document.querySelector("[data-login-feedback]");

        if (feedback) {
            feedback.textContent = link.getAttribute("data-demo-message");
        }
    });
});
