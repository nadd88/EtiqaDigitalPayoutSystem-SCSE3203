(() => {
    const storageKey = "etiqa-emoney-payouts";
    const customerId = "CUS1001";
    function titleCase(value) { return value ? value.charAt(0).toUpperCase() + value.slice(1) : ""; }
    function formatDate(value) { return new Date(`${value}T00:00:00`).toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric" }); }
    function formatTime(value) { return new Date(`1970-01-01T${value}:00`).toLocaleTimeString("en-GB", { hour: "numeric", minute: "2-digit" }); }
    function formatTimestamp(value) { return value ? new Date(value).toLocaleString("en-GB", { day: "2-digit", month: "short", year: "numeric", hour: "numeric", minute: "2-digit" }) : "—"; }
    function formatAmount(amount) { return `RM ${Number(amount).toLocaleString("en-MY", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`; }

    let payouts = [];
    try {
        const saved = localStorage.getItem(storageKey);
        payouts = saved ? JSON.parse(saved) : [
            { id: "PAY1001", customerId: "CUS1001", type: "Insurance Benefit", amount: 1500, date: "2026-12-04", time: "10:25", paymentMethod: "Bank Transfer", paymentReference: "BT-20261204-1001", remarks: "Approved insurance benefit payout.", status: "completed", voidReason: "", voidedAt: "", history: [{ status: "pending", at: "2026-12-04T10:25:00", remark: "Payout record created." }, { status: "processing", at: "2026-12-04T11:10:00", remark: "Bank transfer initiated." }, { status: "completed", at: "2026-12-04T12:05:00", remark: "Payout completed successfully." }] },
            { id: "PAY1003", customerId: "CUS1001", type: "Cash Benefit", amount: 450, date: "2026-12-02", time: "09:45", paymentMethod: "Cheque", paymentReference: "CHQ-2026-1003", remarks: "Cash benefit cheque payout.", status: "pending", voidReason: "", voidedAt: "", history: [{ status: "pending", at: "2026-12-02T09:45:00", remark: "Payout awaiting review." }] }
        ];
        if (!Array.isArray(payouts)) payouts = [];
    } catch {
        payouts = [];
    }

    function displayPayouts() {
        const search = document.getElementById("customerPayoutSearch").value.trim().toLowerCase();
        const status = document.getElementById("customerPayoutStatus").value;
        const matches = payouts.filter(payout =>
            payout.customerId === customerId &&
            payout.id.toLowerCase().includes(search) &&
            (status === "all" || payout.status === status)
        );
        const body = document.getElementById("customerPayoutsBody");
        body.replaceChildren();
        matches.forEach(payout => {
            const row = document.createElement("tr");
            [payout.id, payout.type, formatDate(payout.date)].forEach(value => {
                const cell = document.createElement("td");
                cell.textContent = value;
                row.append(cell);
            });
            const amountCell = document.createElement("td");
            amountCell.className = "amount";
            amountCell.textContent = formatAmount(payout.amount);
            row.append(amountCell);
            const methodCell = document.createElement("td");
            methodCell.textContent = payout.paymentMethod;
            row.append(methodCell);
            const statusCell = document.createElement("td");
            const badge = document.createElement("span");
            badge.className = `status ${payout.status}`;
            badge.textContent = titleCase(payout.status);
            statusCell.append(badge);
            row.append(statusCell);
            const actionCell = document.createElement("td");
            const button = document.createElement("button");
            button.type = "button";
            button.className = "view-link";
            button.dataset.viewPayout = payout.id;
            button.textContent = "View Details";
            actionCell.append(button);
            row.append(actionCell);
            body.append(row);
        });
        document.getElementById("customerPayoutEmpty").hidden = matches.length !== 0;
    }

    function openDetails(payout) {
        document.getElementById("customerPayoutDetailsTitle").textContent = payout.id;
        document.getElementById("customerDetailType").textContent = payout.type;
        document.getElementById("customerDetailAmount").textContent = formatAmount(payout.amount);
        document.getElementById("customerDetailDate").textContent = `${formatDate(payout.date)} · ${formatTime(payout.time)}`;
        document.getElementById("customerDetailMethod").textContent = payout.paymentMethod;
        document.getElementById("customerDetailReference").textContent = payout.paymentReference || "—";
        const status = document.getElementById("customerDetailStatus");
        status.className = `status ${payout.status}`;
        status.textContent = titleCase(payout.status);
        document.getElementById("customerDetailRemarks").textContent = payout.remarks || "—";
        const voidRow = document.getElementById("customerVoidReasonRow");
        voidRow.hidden = payout.status !== "voided";
        document.getElementById("customerDetailVoidReason").textContent = payout.status === "voided"
            ? `${payout.voidReason || "No reason recorded"} · ${formatTimestamp(payout.voidedAt)}`
            : "";
        const history = document.getElementById("customerPayoutHistory");
        history.replaceChildren();
        payout.history.forEach((entry, index) => {
            const item = document.createElement("li");
            if (index === payout.history.length - 1) item.className = "is-current";
            const name = document.createElement("strong");
            name.textContent = titleCase(entry.status);
            const timestamp = document.createElement("small");
            timestamp.textContent = formatTimestamp(entry.at);
            const remark = document.createElement("span");
            remark.textContent = entry.remark;
            item.append(name, timestamp, remark);
            history.append(item);
        });
        document.getElementById("customerPayoutDetails").showModal();
    }

    document.getElementById("customerPayoutSearch").addEventListener("input", displayPayouts);
    document.getElementById("customerPayoutStatus").addEventListener("change", displayPayouts);
    document.getElementById("customerPayoutsBody").addEventListener("click", event => {
        const button = event.target.closest("[data-view-payout]");
        if (!button) return;
        const payout = payouts.find(item => item.id === button.dataset.viewPayout);
        if (payout) openDetails(payout);
    });
    document.querySelectorAll("[data-close-customer-payout]").forEach(button => {
        button.addEventListener("click", () => button.closest("dialog").close());
    });
    document.querySelectorAll("dialog").forEach(dialog => {
        dialog.addEventListener("click", event => { if (event.target === dialog) dialog.close(); });
    });
    displayPayouts();
})();
