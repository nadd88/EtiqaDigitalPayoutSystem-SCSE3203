const withdrawalForm = document.getElementById("withdrawalForm");

if (withdrawalForm) {
    const amountInput = document.getElementById("withdrawalAmount");
    const feedback = document.getElementById("withdrawalFeedback");
    const availableBalance = 2450;

    amountInput.addEventListener("input", () => {
        amountInput.setCustomValidity(
            Number(amountInput.value) > availableBalance
                ? "The amount cannot exceed the available sample balance of RM 2,450.00."
                : ""
        );
        feedback.hidden = true;
    });

    withdrawalForm.addEventListener("submit", event => {
        event.preventDefault();
        amountInput.dispatchEvent(new Event("input"));

        if (!withdrawalForm.reportValidity()) {
            return;
        }

        const amount = Number(amountInput.value).toLocaleString("en-MY", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
        feedback.textContent = `Demo request for RM ${amount} created in this page only. No request was sent and no money was moved.`;
        feedback.hidden = false;
    });
}
